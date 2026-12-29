#pragma once

#include <cstdint>
#include <string>

namespace lightgen {

enum class HardwareTier {
    FLAGSHIP = 0,
    UPPER_MID = 1,
    ECONOMY = 2,
    LIGHTWEIGHT = 3
};

enum class CompatibilityVerdict {
    GUARANTEED = 0,
    BETA = 1,
    UNSUPPORTED_LIGHTWEIGHT = 2
};

struct ProbeResult {
    bool hasVulkan = false;
    int vulkanMajor = 1;
    int vulkanMinor = 0;
    int vulkanPatch = 0;
    uint32_t vendorId = 0;
    uint32_t deviceId = 0;
    std::string gpuRenderer;
    std::string gpuVendor;
    std::string glesVersion;
    double probeLatencyMs = -1.0;
    HardwareTier tier = HardwareTier::ECONOMY;
    CompatibilityVerdict verdict = CompatibilityVerdict::BETA;
    int recommendedAutoFlowCap = 35;
    bool isLowEndCapped2x = false;
    std::string frameGenBlockedReason;
    std::string notes;
};

ProbeResult runHardwareProbe();
std::string probeResultToJson(const ProbeResult& result);

} // namespace lightgen
