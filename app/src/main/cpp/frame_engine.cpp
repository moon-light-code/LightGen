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
    return vertexShaderSource() != nullptr && opticalSynthesisFragmentShaderSource() != nullptr;
}

void OpticalFrameEngine::updateConfig(const FrameEngineConfig& cfg) {
    multiplier_.store(std::clamp(cfg.multiplier, 1.0f, 3.0f), std::memory_order_relaxed);
    flowScalePct_.store(std::clamp(cfg.flowScalePct, 0, 100), std::memory_order_relaxed);
    effectiveFlowCap_.store(std::clamp(cfg.effectiveFlowCap, 20, 100), std::memory_order_relaxed);
    sharpnessPct_.store(std::clamp(cfg.sharpnessPct, 0, 100), std::memory_order_relaxed);
    hdrVibrancePct_.store(std::clamp(cfg.hdrVibrancePct, 0, 100), std::memory_order_relaxed);
    visualFilterMode_.store(std::clamp(cfg.visualFilterMode, 0, 7), std::memory_order_relaxed);
    lowLatencyMode_.store(cfg.lowLatencyMode, std::memory_order_relaxed);
    paused_.store(cfg.paused, std::memory_order_relaxed);
}

void OpticalFrameEngine::onFramePresented(int64_t frameTimestampNs) {
    if (paused_.load(std::memory_order_relaxed)) {
        lastTimestampNs_ = frameTimestampNs;
        return;
    }

    if (lastTimestampNs_ > 0 && frameTimestampNs > lastTimestampNs_) {
        const double deltaMs = static_cast<double>(frameTimestampNs - lastTimestampNs_) / 1e6;
        // Adaptive duplicate-frame & idle-jitter pre-filter: ignore sub-1.0 ms duplicates and long pauses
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

int OpticalFrameEngine::getSurfaceFlingerLeadFrames() const {
    // Hardware-calibrated sfLead = 3 preserved when Low Latency mode is active.
    return lowLatencyMode_.load(std::memory_order_relaxed) ? 3 : 2;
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
    // Pure highp NaN-safe single-blend GLSL shader with optical-flow motion synthesis,
    // CAS spatial sharpness, HDR vibrance, and all 7 v1.0.0 live visual filters.
    return R"GLSL(#version 300 es
precision highp float;
in vec2 vTexCoord;
out vec4 fragColor;

uniform sampler2D uPrevFrame;
uniform sampler2D uCurrFrame;
uniform vec2 uTexelSize;
uniform float uPhase;
uniform float uFlowStep;
uniform float uSharpness;
uniform float uHdrVibrance;
uniform int uVisualFilter; // 0=OFF, 1=NIGHT, 2=EDGE, 3=OLED, 4=ANIME, 5=CYBER, 6=THERMAL, 7=WARM

float luma(vec3 c) {
    return dot(clamp(c, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722));
}

vec2 estimateLocalMotion(vec2 uv) {
    float i0 = luma(texture(uPrevFrame, uv).rgb);
    float i1 = luma(texture(uCurrFrame, uv).rgb);
    float it = i1 - i0;

    float ix = (luma(texture(uCurrFrame, uv + vec2(uTexelSize.x, 0.0)).rgb) -
                luma(texture(uCurrFrame, uv - vec2(uTexelSize.x, 0.0)).rgb)) * 0.5;
    float iy = (luma(texture(uCurrFrame, uv + vec2(0.0, uTexelSize.y)).rgb) -
                luma(texture(uCurrFrame, uv - vec2(0.0, uTexelSize.y)).rgb)) * 0.5;

    float denom = max(ix * ix + iy * iy + 0.008, 1e-4);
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
    float sat = max(maxCh - minCh, 0.0);
    float boost = (1.0 - sat) * (0.45 * uHdrVibrance);
    vec3 vibrant = mix(vec3(y), color, 1.0 + boost);
    vec3 curved = vibrant * vibrant * (3.0 - 2.0 * vibrant);
    return clamp(mix(vibrant, curved, 0.22 * uHdrVibrance), 0.0, 1.0);
}

vec3 applyVisualFilter(vec3 color, vec2 uv) {
    if (uVisualFilter == 0) return color;
    float y = luma(color);

    if (uVisualFilter == 1) {
        // 1: Shadow / Night-Vision (safe shadow lift + phosphor green tint)
        float lifted = pow(max(y, 1e-4), 0.62);
        vec3 liftedRgb = color * (lifted / max(y, 0.02));
        return clamp(mix(liftedRgb, vec3(0.28, 1.0, 0.42) * lifted, 0.42), 0.0, 1.0);
    }
    if (uVisualFilter == 2) {
        // 2: Tactical Edge (Sobel micro-contrast highlight)
        float gx = luma(texture(uCurrFrame, uv + vec2(uTexelSize.x, 0.0)).rgb) -
                   luma(texture(uCurrFrame, uv - vec2(uTexelSize.x, 0.0)).rgb);
        float gy = luma(texture(uCurrFrame, uv + vec2(0.0, uTexelSize.y)).rgb) -
                   luma(texture(uCurrFrame, uv - vec2(0.0, uTexelSize.y)).rgb);
        float edge = clamp(sqrt(gx * gx + gy * gy) * 2.2, 0.0, 1.0);
        return clamp(color + vec3(0.35, 0.92, 1.0) * edge * 0.45, 0.0, 1.0);
    }
    if (uVisualFilter == 3) {
        // 3: True OLED Black (crisp near-black cutoff + clean contrast)
        vec3 deep = max(color - vec3(0.045), vec3(0.0)) * 1.06;
        return clamp(deep, 0.0, 1.0);
    }
    if (uVisualFilter == 4) {
        // 4: Anime / Cel-Shaded (vivid saturation + smooth quantized shading)
        vec3 sat = mix(vec3(y), color, 1.28);
        vec3 quant = floor(clamp(sat, 0.0, 1.0) * 10.0) / 10.0;
        return clamp(mix(sat, quant, 0.35), 0.0, 1.0);
    }
    if (uVisualFilter == 5) {
        // 5: Cyberpunk (cool cyan shadows + neon magenta highlights)
        vec3 shadowTint = vec3(0.08, 0.72, 0.96);
        vec3 highTint = vec3(0.98, 0.24, 0.72);
        vec3 grade = mix(shadowTint, highTint, clamp(y * 1.25, 0.0, 1.0));
        return clamp(mix(color, color * 0.65 + grade * y * 0.65, 0.48), 0.0, 1.0);
    }
    if (uVisualFilter == 6) {
        // 6: Thermal Scope (ironbow false-color gradient)
        vec3 col = mix(vec3(0.08, 0.05, 0.38), vec3(0.85, 0.16, 0.42), smoothstep(0.1, 0.55, y));
        col = mix(col, vec3(1.0, 0.88, 0.28), smoothstep(0.55, 0.92, y));
        return clamp(mix(color, col, 0.72), 0.0, 1.0);
    }
    // 7: Eye-Care Warm (gentle blue-light reduction)
    return clamp(color * vec3(1.03, 0.96, 0.82), 0.0, 1.0);
}

void main() {
    vec2 motion = estimateLocalMotion(vTexCoord);
    vec2 prevUv = clamp(vTexCoord - motion * uPhase, vec2(0.0), vec2(1.0));
    vec2 currUv = clamp(vTexCoord + motion * (1.0 - uPhase), vec2(0.0), vec2(1.0));

    vec3 prevSample = texture(uPrevFrame, prevUv).rgb;
    vec3 currSample = texture(uCurrFrame, currUv).rgb;
    vec3 blended = mix(prevSample, currSample, clamp(uPhase, 0.0, 1.0));

    vec3 sharpened = applyCasSharpness(blended, vTexCoord);
    vec3 graded = applyHdrVibrance(sharpened);
    vec3 filtered = applyVisualFilter(graded, vTexCoord);
    fragColor = vec4(clamp(filtered, 0.0, 1.0), 1.0);
}
)GLSL";
}

} // namespace lightgen
