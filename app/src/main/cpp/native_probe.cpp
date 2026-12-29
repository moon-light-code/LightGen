#include "native_probe.h"

#include <EGL/egl.h>
#include <GLES3/gl3.h>
#include <android/log.h>
#include <dlfcn.h>

#include <algorithm>
#include <chrono>
#include <cctype>
#include <cstdint>
#include <cstdio>
#include <sstream>
#include <vector>

#define LG_LOG_TAG "LightGenProbe"
#define LG_LOGI(...) __android_log_print(ANDROID_LOG_INFO, LG_LOG_TAG, __VA_ARGS__)

namespace lightgen {

namespace {

typedef uint32_t VkFlags;
typedef uint32_t VkBool32;
typedef struct VkInstance_T* VkInstance;
typedef struct VkPhysicalDevice_T* VkPhysicalDevice;

constexpr uint32_t VK_MAKE_API_VERSION_1_1 = (1U << 22) | (1U << 12);

struct VkApplicationInfo {
    int32_t sType;
    const void* pNext;
    const char* pApplicationName;
    uint32_t applicationVersion;
    const char* pEngineName;
    uint32_t engineVersion;
    uint32_t apiVersion;
};

struct VkInstanceCreateInfo {
    int32_t sType;
    const void* pNext;
    VkFlags flags;
    const VkApplicationInfo* pApplicationInfo;
    uint32_t enabledLayerCount;
    const char* const* ppEnabledLayerNames;
    uint32_t enabledExtensionCount;
    const char* const* ppEnabledExtensionNames;
};

struct VkPhysicalDeviceProperties {
    uint32_t apiVersion;
    uint32_t driverVersion;
    uint32_t vendorID;
    uint32_t deviceID;
    uint32_t deviceType;
    char deviceName[256];
    uint8_t pipelineCacheUUID[16];
    uint8_t limitsAndSparse[600];
};

struct VkQueueFamilyProperties {
    VkFlags queueFlags;
    uint32_t queueCount;
    uint32_t timestampValidBits;
    uint32_t minImageTransferGranularity[3];
};

using PFN_vkCreateInstance = int32_t (*)(const VkInstanceCreateInfo*, const void*, VkInstance*);
using PFN_vkDestroyInstance = void (*)(VkInstance, const void*);
using PFN_vkEnumeratePhysicalDevices = int32_t (*)(VkInstance, uint32_t*, VkPhysicalDevice*);
using PFN_vkGetPhysicalDeviceProperties = void (*)(VkPhysicalDevice, VkPhysicalDeviceProperties*);
using PFN_vkGetPhysicalDeviceQueueFamilyProperties = void (*)(VkPhysicalDevice, uint32_t*, VkQueueFamilyProperties*);

std::string toLowerAscii(std::string value) {
    std::transform(value.begin(), value.end(), value.begin(), [](unsigned char c) {
        return static_cast<char>(std::tolower(c));
    });
    return value;
}

std::string escapeJson(const std::string& input) {
    std::ostringstream out;
    for (char ch : input) {
        switch (ch) {
            case '\\': out << "\\\\"; break;
            case '"': out << "\\\""; break;
            case '\n': out << "\\n"; break;
            case '\r': out << "\\r"; break;
            case '\t': out << "\\t"; break;
            default: out << ch; break;
        }
    }
    return out.str();
}

void queryGlesInfo(ProbeResult& result) {
    EGLDisplay display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (display == EGL_NO_DISPLAY) {
        return;
    }

    EGLint major = 0, minor = 0;
    if (!eglInitialize(display, &major, &minor)) {
        return;
    }

    const EGLint configAttribs[] = {
        EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT,
        EGL_RED_SIZE, 8,
        EGL_GREEN_SIZE, 8,
        EGL_BLUE_SIZE, 8,
        EGL_ALPHA_SIZE, 8,
        EGL_NONE
    };
    EGLConfig config = nullptr;
    EGLint numConfigs = 0;
    if (!eglChooseConfig(display, configAttribs, &config, 1, &numConfigs) || numConfigs < 1) {
        eglTerminate(display);
        return;
    }

    const EGLint pbufferAttribs[] = { EGL_WIDTH, 16, EGL_HEIGHT, 16, EGL_NONE };
    EGLSurface surface = eglCreatePbufferSurface(display, config, pbufferAttribs);
    const EGLint ctxAttribs[] = { EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE };
    EGLContext context = eglCreateContext(display, config, EGL_NO_CONTEXT, ctxAttribs);

    if (surface != EGL_NO_SURFACE && context != EGL_NO_CONTEXT &&
        eglMakeCurrent(display, surface, surface, context)) {
        const auto* renderer = reinterpret_cast<const char*>(glGetString(GL_RENDERER));
        const auto* vendor = reinterpret_cast<const char*>(glGetString(GL_VENDOR));
        const auto* version = reinterpret_cast<const char*>(glGetString(GL_VERSION));
        if (renderer) result.gpuRenderer = renderer;
        if (vendor) result.gpuVendor = vendor;
        if (version) result.glesVersion = version;

        const auto t0 = std::chrono::steady_clock::now();
        glViewport(0, 0, 16, 16);
        glClearColor(0.02f, 0.02f, 0.03f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT);
        glFinish();
        const auto t1 = std::chrono::steady_clock::now();
        result.probeLatencyMs = std::chrono::duration<double, std::milli>(t1 - t0).count();
    }

    eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context);
    if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface);
    eglTerminate(display);
}

void queryVulkanInfo(ProbeResult& result, bool& hasComputeQueue) {
    hasComputeQueue = false;
    void* lib = dlopen("libvulkan.so", RTLD_NOW | RTLD_LOCAL);
    if (!lib) {
        return;
    }

    auto createInstance = reinterpret_cast<PFN_vkCreateInstance>(dlsym(lib, "vkCreateInstance"));
    auto destroyInstance = reinterpret_cast<PFN_vkDestroyInstance>(dlsym(lib, "vkDestroyInstance"));
    auto enumDevices = reinterpret_cast<PFN_vkEnumeratePhysicalDevices>(dlsym(lib, "vkEnumeratePhysicalDevices"));
    auto getProps = reinterpret_cast<PFN_vkGetPhysicalDeviceProperties>(dlsym(lib, "vkGetPhysicalDeviceProperties"));
    auto getQueues = reinterpret_cast<PFN_vkGetPhysicalDeviceQueueFamilyProperties>(
        dlsym(lib, "vkGetPhysicalDeviceQueueFamilyProperties"));

    if (!createInstance || !destroyInstance || !enumDevices || !getProps) {
        dlclose(lib);
        return;
    }

    VkApplicationInfo appInfo{};
    appInfo.sType = 0;
    appInfo.pApplicationName = "LightGen";
    appInfo.applicationVersion = 2;
    appInfo.pEngineName = "LightGenOptical";
    appInfo.engineVersion = 2;
    appInfo.apiVersion = VK_MAKE_API_VERSION_1_1;

    VkInstanceCreateInfo instInfo{};
    instInfo.sType = 1;
    instInfo.pApplicationInfo = &appInfo;

    VkInstance instance = nullptr;
    if (createInstance(&instInfo, nullptr, &instance) != 0 || !instance) {
        dlclose(lib);
        return;
    }

    uint32_t devCount = 0;
    if (enumDevices(instance, &devCount, nullptr) == 0 && devCount > 0) {
        std::vector<VkPhysicalDevice> devices(devCount);
        if (enumDevices(instance, &devCount, devices.data()) == 0 && !devices.empty()) {
            VkPhysicalDeviceProperties props{};
            getProps(devices[0], &props);

            result.hasVulkan = true;
            result.vulkanMajor = static_cast<int>((props.apiVersion >> 22) & 0x7FU);
            result.vulkanMinor = static_cast<int>((props.apiVersion >> 12) & 0x3FFU);
            result.vulkanPatch = static_cast<int>(props.apiVersion & 0xFFFU);
            result.vendorId = props.vendorID;
            result.deviceId = props.deviceID;
            if (result.gpuRenderer.empty() && props.deviceName[0] != '\0') {
                result.gpuRenderer = props.deviceName;
            }

            if (getQueues) {
                uint32_t qCount = 0;
                getQueues(devices[0], &qCount, nullptr);
                if (qCount > 0) {
                    std::vector<VkQueueFamilyProperties> queues(qCount);
                    getQueues(devices[0], &qCount, queues.data());
                    for (const auto& q : queues) {
                        if ((q.queueFlags & 0x2U) != 0U) {
                            hasComputeQueue = true;
                            break;
                        }
                    }
                }
            }
        }
    }

    destroyInstance(instance, nullptr);
    dlclose(lib);
}

void classifyHardware(ProbeResult& result, bool hasComputeQueue) {
    const std::string lower = toLowerAscii(result.gpuRenderer + " " + result.gpuVendor);

#if !defined(__aarch64__) && !defined(__x86_64__)
    result.tier = HardwareTier::LIGHTWEIGHT;
    result.verdict = CompatibilityVerdict::UNSUPPORTED_LIGHTWEIGHT;
    result.recommendedAutoFlowCap = 20;
    result.isLowEndCapped2x = true;
    result.frameGenBlockedReason = "32-bit device ABI detected. Frame Generation requires 64-bit hardware with Vulkan 1.1+ compute.";
    result.notes = "Lightweight Performance Mode unlocked: Booster, Sharpness, HDR, Refresh Lock, HUD & Crosshair.";
    return;
#endif

    // Strict incompatible chip / software renderer rejection
    const bool isPowerVr = lower.find("powervr") != std::string::npos || lower.find("rogue") != std::string::npos;
    const bool isSoftwareVulkan = lower.find("llvmpipe") != std::string::npos ||
                                  lower.find("swiftshader") != std::string::npos ||
                                  lower.find("lavapipe") != std::string::npos ||
                                  lower.find("software") != std::string::npos;
    const bool legacyGpu = lower.find("adreno (tm) 50") != std::string::npos ||
                           lower.find("adreno (tm) 4") != std::string::npos ||
                           lower.find("mali-t") != std::string::npos ||
                           lower.find("mali-4") != std::string::npos;
    const bool lackingVulkan11 = !result.hasVulkan ||
                                 result.vulkanMajor < 1 ||
                                 (result.vulkanMajor == 1 && result.vulkanMinor < 1);

    if (isPowerVr || isSoftwareVulkan || legacyGpu || lackingVulkan11) {
        result.tier = HardwareTier::LIGHTWEIGHT;
        result.verdict = CompatibilityVerdict::UNSUPPORTED_LIGHTWEIGHT;
        result.recommendedAutoFlowCap = 20;
        result.isLowEndCapped2x = true;
        if (isPowerVr) {
            result.frameGenBlockedReason = "PowerVR GPU lacks real-time compute optical flow support. Frame Gen blocked.";
        } else if (isSoftwareVulkan) {
            result.frameGenBlockedReason = "Software/CPU Vulkan renderer detected. Hardware Vulkan 1.1+ GPU required.";
        } else if (lackingVulkan11) {
            result.frameGenBlockedReason = "Device graphics driver is below Vulkan 1.1. Frame Generation blocked.";
        } else {
            result.frameGenBlockedReason = "Legacy GPU architecture lacks hardware Vulkan 1.1+ compute headroom.";
        }
        result.notes = "Lightweight Performance Mode unlocked: Booster, Visual Filters, Sharpness, HDR, HUD, Crosshair & Vault.";
        return;
    }

    // Flagship Adreno 7xx/8xx, Immortalis / Mali-G720, Xclipse 920/940+
    if (lower.find("adreno (tm) 8") != std::string::npos ||
        lower.find("adreno (tm) 750") != std::string::npos ||
        lower.find("adreno (tm) 740") != std::string::npos ||
        lower.find("adreno (tm) 735") != std::string::npos ||
        lower.find("adreno (tm) 730") != std::string::npos ||
        lower.find("adreno (tm) 725") != std::string::npos ||
        lower.find("immortalis") != std::string::npos ||
        lower.find("mali-g720") != std::string::npos ||
        lower.find("mali-g715") != std::string::npos ||
        lower.find("xclipse 9") != std::string::npos) {
        result.tier = HardwareTier::FLAGSHIP;
        result.verdict = CompatibilityVerdict::GUARANTEED;
        result.recommendedAutoFlowCap = 100;
        result.isLowEndCapped2x = false;
        result.notes = "Full optical synthesis unlocked: 2x, 3x & Custom multipliers with up to 100% Flow Scale headroom.";
        return;
    }

    // Samsung Galaxy A56 (Exynos 1580 / Xclipse 540) & Xclipse 530/540 dedicated tuning
    if (lower.find("xclipse 540") != std::string::npos ||
        lower.find("exynos 1580") != std::string::npos ||
        lower.find("xclipse 530") != std::string::npos ||
        lower.find("xclipse") != std::string::npos) {
        result.tier = HardwareTier::UPPER_MID;
        result.verdict = CompatibilityVerdict::GUARANTEED;
        result.recommendedAutoFlowCap = 75;
        result.isLowEndCapped2x = false;
        result.notes = "Samsung Exynos Xclipse tuned profile active (incl. Galaxy A56 / Xclipse 540) with adaptive AUTO Flow Scale.";
        return;
    }

    // Upper-Mid Adreno 720 / 650 / 660, Mali-G710 / G615
    if (lower.find("adreno (tm) 720") != std::string::npos ||
        lower.find("adreno (tm) 660") != std::string::npos ||
        lower.find("adreno (tm) 650") != std::string::npos ||
        lower.find("mali-g710") != std::string::npos ||
        lower.find("mali-g615") != std::string::npos) {
        result.tier = HardwareTier::UPPER_MID;
        result.verdict = CompatibilityVerdict::GUARANTEED;
        result.recommendedAutoFlowCap = (result.vulkanMinor < 2) ? 35 : 75;
        result.isLowEndCapped2x = false;
        result.notes = "Balanced Upper-Mid synthesis with thermal-adaptive AUTO Flow Scale.";
        return;
    }

    // Economy Mode with sealed 2x cap (Adreno 610/618/619/642/702/710, Mali-G57/G68/G77/G78/G610)
    if (lower.find("adreno") != std::string::npos ||
        lower.find("mali") != std::string::npos) {
        result.tier = HardwareTier::ECONOMY;
        result.verdict = hasComputeQueue ? CompatibilityVerdict::GUARANTEED : CompatibilityVerdict::BETA;
        result.recommendedAutoFlowCap = 35;
        result.isLowEndCapped2x = true;
        result.notes = "Economy Mode (sealed 2x cap, 20%-35% Flow Scale) for smooth, thermal-safe 30 -> 60 FPS synthesis.";
        return;
    }

    // Other / Unknown Vulkan 1.1+ driver -> Driver Check with sealed 2x safety cap
    result.tier = HardwareTier::ECONOMY;
    result.verdict = CompatibilityVerdict::BETA;
    result.recommendedAutoFlowCap = 35;
    result.isLowEndCapped2x = true;
    result.notes = "Driver Check active. Capped at 2x with AUTO or 20%-35% Flow Scale for safety.";
}

} // namespace

ProbeResult runHardwareProbe() {
    ProbeResult result;
    bool hasComputeQueue = false;
    queryGlesInfo(result);
    queryVulkanInfo(result, hasComputeQueue);
    if (result.gpuRenderer.empty()) {
        result.gpuRenderer = "Hardware GPU";
    }
    classifyHardware(result, hasComputeQueue);
    LG_LOGI("GPU=%s Vulkan=%d.%d.%d Tier=%d Verdict=%d LowEndCap=%d",
            result.gpuRenderer.c_str(),
            result.vulkanMajor,
            result.vulkanMinor,
            result.vulkanPatch,
            static_cast<int>(result.tier),
            static_cast<int>(result.verdict),
            result.isLowEndCapped2x ? 1 : 0);
    return result;
}

std::string probeResultToJson(const ProbeResult& result) {
    std::ostringstream out;
    out << "{"
        << "\"hasVulkan\":" << (result.hasVulkan ? "true" : "false") << ","
        << "\"vulkanMajor\":" << result.vulkanMajor << ","
        << "\"vulkanMinor\":" << result.vulkanMinor << ","
        << "\"vulkanPatch\":" << result.vulkanPatch << ","
        << "\"vendorId\":" << result.vendorId << ","
        << "\"deviceId\":" << result.deviceId << ","
        << "\"gpuRenderer\":\"" << escapeJson(result.gpuRenderer) << "\","
        << "\"gpuVendor\":\"" << escapeJson(result.gpuVendor) << "\","
        << "\"glesVersion\":\"" << escapeJson(result.glesVersion) << "\","
        << "\"probeLatencyMs\":" << result.probeLatencyMs << ","
        << "\"tier\":" << static_cast<int>(result.tier) << ","
        << "\"verdict\":" << static_cast<int>(result.verdict) << ","
        << "\"recommendedAutoFlowCap\":" << result.recommendedAutoFlowCap << ","
        << "\"isLowEndCapped2x\":" << (result.isLowEndCapped2x ? "true" : "false") << ","
        << "\"frameGenBlockedReason\":\"" << escapeJson(result.frameGenBlockedReason) << "\","
        << "\"notes\":\"" << escapeJson(result.notes) << "\""
        << "}";
    return out.str();
}

} // namespace lightgen
