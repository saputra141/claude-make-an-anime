#include <jni.h>
#include <vulkan/vulkan.h>
#include <sstream>
#include <string>
#include <vector>
#include <iomanip>

static std::string versionString(uint32_t v) {
    std::ostringstream s;
    s << VK_VERSION_MAJOR(v) << "." << VK_VERSION_MINOR(v) << "." << VK_VERSION_PATCH(v);
    return s.str();
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_freemotionstudio_vulkan_MainActivity_nativeProbe(JNIEnv* env, jobject) {
    std::ostringstream out;
    out << "FREE MOTION STUDIO / VULKAN PROBE\n";
    out << "==============================\n\n";

    uint32_t loaderVersion = VK_API_VERSION_1_0;
    auto enumerateVersion = reinterpret_cast<PFN_vkEnumerateInstanceVersion>(
        vkGetInstanceProcAddr(VK_NULL_HANDLE, "vkEnumerateInstanceVersion"));
    if (enumerateVersion) enumerateVersion(&loaderVersion);
    out << "Vulkan loader API: " << versionString(loaderVersion) << "\n";

    VkApplicationInfo app{VK_STRUCTURE_TYPE_APPLICATION_INFO};
    app.pApplicationName = "Free Motion Studio";
    app.applicationVersion = VK_MAKE_VERSION(0, 1, 0);
    app.pEngineName = "Free Motion Studio Native";
    app.engineVersion = VK_MAKE_VERSION(0, 1, 0);
    app.apiVersion = loaderVersion < VK_API_VERSION_1_1 ? loaderVersion : VK_API_VERSION_1_1;

    VkInstanceCreateInfo create{VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO};
    create.pApplicationInfo = &app;
    VkInstance instance = VK_NULL_HANDLE;
    VkResult result = vkCreateInstance(&create, nullptr, &instance);
    if (result != VK_SUCCESS) {
        out << "Instance creation: FAILED (" << result << ")\n";
        out << "This device/driver did not allow Vulkan instance creation.\n";
        return env->NewStringUTF(out.str().c_str());
    }
    out << "Vulkan instance: SUCCESS\n";

    uint32_t count = 0;
    result = vkEnumeratePhysicalDevices(instance, &count, nullptr);
    if (result != VK_SUCCESS || count == 0) {
        out << "Physical devices: none (result " << result << ")\n";
        vkDestroyInstance(instance, nullptr);
        return env->NewStringUTF(out.str().c_str());
    }
    std::vector<VkPhysicalDevice> devices(count);
    vkEnumeratePhysicalDevices(instance, &count, devices.data());
    out << "Physical devices: " << count << "\n\n";

    for (uint32_t i = 0; i < count; ++i) {
        VkPhysicalDeviceProperties props{};
        vkGetPhysicalDeviceProperties(devices[i], &props);
        out << "DEVICE " << (i + 1) << "\n";
        out << "Name: " << props.deviceName << "\n";
        out << "Type: " << (props.deviceType == VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU ? "Discrete GPU" :
                            props.deviceType == VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU ? "Integrated GPU" :
                            props.deviceType == VK_PHYSICAL_DEVICE_TYPE_CPU ? "CPU" : "Other") << "\n";
        out << "API: " << versionString(props.apiVersion) << "\n";
        out << "Driver: " << versionString(props.driverVersion) << "\n";
        out << "Vendor ID: 0x" << std::hex << props.vendorID << std::dec << "\n";
        out << "Device ID: 0x" << std::hex << props.deviceID << std::dec << "\n";

        uint32_t qCount = 0;
        vkGetPhysicalDeviceQueueFamilyProperties(devices[i], &qCount, nullptr);
        std::vector<VkQueueFamilyProperties> queues(qCount);
        vkGetPhysicalDeviceQueueFamilyProperties(devices[i], &qCount, queues.data());
        bool graphics = false, compute = false, transfer = false;
        for (const auto& q : queues) {
            graphics |= (q.queueFlags & VK_QUEUE_GRAPHICS_BIT) != 0;
            compute |= (q.queueFlags & VK_QUEUE_COMPUTE_BIT) != 0;
            transfer |= (q.queueFlags & VK_QUEUE_TRANSFER_BIT) != 0;
        }
        out << "Queue families: " << qCount << "\n";
        out << "Graphics queue: " << (graphics ? "YES" : "NO") << "\n";
        out << "Compute queue: " << (compute ? "YES" : "NO") << "\n";
        out << "Transfer queue: " << (transfer ? "YES" : "NO") << "\n";

        VkPhysicalDeviceMemoryProperties memory{};
        vkGetPhysicalDeviceMemoryProperties(devices[i], &memory);
        VkDeviceSize deviceLocal = 0;
        for (uint32_t h = 0; h < memory.memoryHeapCount; ++h) {
            if (memory.memoryHeaps[h].flags & VK_MEMORY_HEAP_DEVICE_LOCAL_BIT)
                deviceLocal += memory.memoryHeaps[h].size;
        }
        out << "Device-local heap: " << std::fixed << std::setprecision(1)
            << (static_cast<double>(deviceLocal) / (1024.0 * 1024.0)) << " MiB\n";
        out << "\n";
    }

    vkDestroyInstance(instance, nullptr);
    out << "RESULT: Vulkan device enumeration completed.\n";
    out << "NOTE: This is a capability probe, not an AI/video benchmark.\n";
    out << "No model was loaded and no GPU compute workload was dispatched.\n";
    return env->NewStringUTF(out.str().c_str());
}
