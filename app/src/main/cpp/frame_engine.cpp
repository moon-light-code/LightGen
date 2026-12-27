#include "frame_engine.h"

#include <GLES3/gl3.h>
#include <algorithm>
#include <cmath>
#include <vector>

namespace lightgen {

OpticalFrameEngine::~OpticalFrameEngine() {
    resetStats();
}

bool OpticalFrameEngine::initShaders() {
    // Shaders are validated on-demand by GL pipeline setup in the render loop.
    return vertexShaderSource() != nullptr && opticalSynthesisFragmentShaderSource() != nullptr;
}

void OpticalFrameEngine::updateConfig(const FrameEngineConfig& cfg) {
    multiplier_.store(std::clamp(cfg.multiplier, 1.0f, 3.0f), std::memory_order_relaxed);
    flowScalePct_.store(std::clamp(cfg.flowScalePct, 0, 100), std::memory_order_relaxed);
    effectiveFlowCap_.store(std::clamp(cfg.effectiveFlowCap, 20, 100), std::memory_order_relaxed);
    sharpnessPct_.store(std::clamp(cfg.sharpnessPct, 0, 100), std::memory_order_relaxed);
    hdrVibrancePct_.store(std::clamp(cfg.hdrVibrancePct, 0, 100), std::memory_order_relaxed);
    paused_.store(cfg.paused, std::memory_order_relaxed);
}

void OpticalFrameEngine::onFramePresented(int64_t frameTimestampNs) {
    if (paused_.load(std::memory_order_relaxed)) {
        lastTimestampNs_ = frameTimestampNs;
        return;
    }

    if (lastTimestampNs_ > 0 && frameTimestampNs > lastTimestampNs_) {
        const double deltaMs = static_cast<double>(frameTimestampNs - lastTimestampNs_) / 1e6;
        if (deltaMs > 1.0 && deltaMs < 1000.0) {
            frameTimesMs_[writeIdx_] = deltaMs;
            writeIdx_ = (writeIdx_ + 1) % kHistorySize;
            sampleCount_ = std::min(sampleCount_ + 1, kHistorySize);

            double sumMs = 0.0;
            std::vector<double> sorted;
            sorted.reserve(sampleCount_);
            for (int i = 0; i < sampleCount_; ++i) {
                sumMs += frameTimesMs_[i];
                sorted.push_back(frameTimesMs_[i]);
            }

            const double avgMs = sumMs / static_cast<double>(sampleCount_);
            const float rawFps = static_cast<float>(1000.0 / std::max(avgMs, 1.0));
            const float mult = multiplier_.load(std::memory_order_relaxed);
            currentFps_.store(rawFps * mult, std::memory_order_relaxed);

            // 1% low derived from 99th percentile slowest frame interval
            std::sort(sorted.begin(), sorted.end());
            const size_t idx99 = std::min(sorted.size() - 1,
                                          static_cast<size_t>(std::floor(sorted.size() * 0.99)));
            const float lowFps = static_cast<float>(1000.0 / std::max(sorted[idx99], 1.0));
            onePercentLow_.store(lowFps * mult, std::memory_order_relaxed);
        }
    }
    lastTimestampNs_ = frameTimestampNs;
}

void OpticalFrameEngine::resetStats() {
    writeIdx_ = 0;
    sampleCount_ = 0;
    lastTimestampNs_ = 0;
    currentFps_.store(0.0f, std::memory_order_relaxed);
    onePercentLow_.store(0.0f, std::memory_order_relaxed);
}

int OpticalFrameEngine::getEffectiveFlowPct() const {
    const int configured = flowScalePct_.load(std::memory_order_relaxed);
    if (configured == 0) {
        return effectiveFlowCap_.load(std::memory_order_relaxed);
    }
    return configured;
}

float OpticalFrameEngine::getCurrentOutputFps() const {
    return currentFps_.load(std::memory_order_relaxed);
}

float OpticalFrameEngine::getOnePercentLowFps() const {
    return onePercentLow_.load(std::memory_order_relaxed);
}

const char* OpticalFrameEngine::vertexShaderSource() {
    return R"GLSL(#version 300 es
precision highp float;
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aTexCoord;
out vec2 vTexCoord;
void main() {
    vTexCoord = aTexCoord;
    gl_Position = vec4(aPos, 0.0, 1.0);
}
)GLSL";
}

const char* OpticalFrameEngine::opticalSynthesisFragmentShaderSource() {
    // Pure highp GLSL shader implementing optical-flow motion interpolation,
    // contrast-adaptive spatial sharpness, and HDR vibrance tone-mapping.
    return R"GLSL(#version 300 es
precision highp float;
in vec2 vTexCoord;
out vec4 fragColor;

uniform sampler2D uPrevFrame;
uniform sampler2D uCurrFrame;
uniform vec2 uTexelSize;
uniform float uPhase;        // 0.0 .. 1.0 between prev and curr
uniform float uFlowStep;     // Normalized search radius controlled by Flow Scale
uniform float uSharpness;    // 0.0 .. 1.0
uniform float uHdrVibrance;  // 0.0 .. 1.0

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

vec2 estimateLocalMotion(vec2 uv) {
    // Lightweight branchless spatial-temporal gradient optical flow (Lucas-Kanade step)
    float i0 = luma(texture(uPrevFrame, uv).rgb);
    float i1 = luma(texture(uCurrFrame, uv).rgb);
    float it = i1 - i0;

    float ix = (luma(texture(uCurrFrame, uv + vec2(uTexelSize.x, 0.0)).rgb) -
                luma(texture(uCurrFrame, uv - vec2(uTexelSize.x, 0.0)).rgb)) * 0.5;
    float iy = (luma(texture(uCurrFrame, uv + vec2(0.0, uTexelSize.y)).rgb) -
                luma(texture(uCurrFrame, uv - vec2(0.0, uTexelSize.y)).rgb)) * 0.5;

    float denom = ix * ix + iy * iy + 0.008;
    vec2 flow = -it * vec2(ix, iy) / denom;
    return clamp(flow * uTexelSize * (4.0 * uFlowStep), vec2(-0.02), vec2(0.02));
}

vec3 applyCasSharpness(vec3 center, vec2 uv) {
    if (uSharpness <= 0.001) return center;
    vec3 n = texture(uCurrFrame, uv + vec2(0.0, uTexelSize.y)).rgb;
    vec3 s = texture(uCurrFrame, uv - vec2(0.0, uTexelSize.y)).rgb;
    vec3 e = texture(uCurrFrame, uv + vec2(uTexelSize.x, 0.0)).rgb;
    vec3 w = texture(uCurrFrame, uv - vec2(uTexelSize.x, 0.0)).rgb;
    vec3 minC = min(center, min(min(n, s), min(e, w)));
    vec3 maxC = max(center, max(max(n, s), max(e, w)));
    vec3 ringFree = clamp((4.0 * center - (n + s + e + w)) * 0.25, -0.15, 0.15);
    return clamp(center + ringFree * uSharpness, minC * 0.92, maxC * 1.08);
}

vec3 applyHdrVibrance(vec3 color) {
    if (uHdrVibrance <= 0.001) return color;
    float y = luma(color);
    float maxCh = max(color.r, max(color.g, color.b));
    float minCh = min(color.r, min(color.g, color.b));
    float sat = maxCh - minCh;
    float boost = (1.0 - sat) * (0.45 * uHdrVibrance);
    vec3 vibrant = mix(vec3(y), color, 1.0 + boost);
    // Gentle S-curve highlight contrast without crushing dark shadows
    vec3 curved = vibrant * vibrant * (3.0 - 2.0 * vibrant);
    return clamp(mix(vibrant, curved, 0.22 * uHdrVibrance), 0.0, 1.0);
}

void main() {
    vec2 motion = estimateLocalMotion(vTexCoord);
    vec2 prevUv = clamp(vTexCoord - motion * uPhase, vec2(0.0), vec2(1.0));
    vec2 currUv = clamp(vTexCoord + motion * (1.0 - uPhase), vec2(0.0), vec2(1.0));

    vec3 prevSample = texture(uPrevFrame, prevUv).rgb;
    vec3 currSample = texture(uCurrFrame, currUv).rgb;
    vec3 blended = mix(prevSample, currSample, uPhase);

    vec3 sharpened = applyCasSharpness(blended, vTexCoord);
    vec3 graded = applyHdrVibrance(sharpened);
    fragColor = vec4(graded, 1.0);
}
)GLSL";
}

} // namespace lightgen
