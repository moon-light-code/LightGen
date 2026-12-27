#pragma once

#include <android/native_window.h>

#include <atomic>
#include <cstdint>

namespace lightgen {

struct FrameEngineConfig {
    float multiplier = 3.0f;      // 1.0 = OFF, 2.0, 3.0, or 1.0..3.0 custom
    int flowScalePct = 0;         // 0 = AUTO, otherwise 20..100
    int effectiveFlowCap = 100;   // Thermal/tier cap applied when AUTO is selected
    int sharpnessPct = 0;         // 0..100 CAS spatial sharpening
    int hdrVibrancePct = 0;       // 0..100 HDR color vibrance
    bool paused = false;          // Auto-paused on Home/Recents/Notification shade
};

class OpticalFrameEngine {
public:
    OpticalFrameEngine() = default;
    ~OpticalFrameEngine();

    bool initShaders();
    void updateConfig(const FrameEngineConfig& cfg);
    void onFramePresented(int64_t frameTimestampNs);
    void resetStats();

    // Computes shader parameters used by GLES3 synthesis & post-processing passes.
    int getEffectiveFlowPct() const;
    float getCurrentOutputFps() const;
    float getOnePercentLowFps() const;

    static const char* vertexShaderSource();
    static const char* opticalSynthesisFragmentShaderSource();

private:
    std::atomic<float> multiplier_{3.0f};
    std::atomic<int> flowScalePct_{0};
    std::atomic<int> effectiveFlowCap_{100};
    std::atomic<int> sharpnessPct_{0};
    std::atomic<int> hdrVibrancePct_{0};
    std::atomic<bool> paused_{false};

    static constexpr int kHistorySize = 120;
    double frameTimesMs_[kHistorySize]{};
    int writeIdx_ = 0;
    int sampleCount_ = 0;
    int64_t lastTimestampNs_ = 0;
    std::atomic<float> currentFps_{0.0f};
    std::atomic<float> onePercentLow_{0.0f};
};

} // namespace lightgen
