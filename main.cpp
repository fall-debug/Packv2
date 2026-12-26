#include <jni.h>
#include <android/log.h>
#include <pthread.h>
#include <unistd.h>
#include <sys/mman.h>
#include <dlfcn.h>
#include <cstring>
#include <cstdio>
#include <cstdlib>
#include <vector>

#define LOG_TAG "FelixMenu"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

static bool g_GodMode     = false;
static bool g_OneHitKill  = false;
static bool g_FreezeEnemy = false;
static bool g_HighSpeed   = false;

static uintptr_t g_LibBase = 0;
static size_t    g_LibSize = 0;

bool FindLibraryRange(const char* libName, uintptr_t& baseOut, size_t& sizeOut) {
    FILE* fp = fopen("/proc/self/maps", "r");
    if (!fp) return false;

    char line[512];
    uintptr_t start = 0, end = 0;
    bool found = false;

    while (fgets(line, sizeof(line), fp)) {
        if (strstr(line, libName)) {
            uintptr_t s = 0, e = 0;
            if (sscanf(line, "%lx-%lx", &s, &e) == 2) {
                if (!found) {
                    start = s;
                    found = true;
                }
                end = e;
            }
        }
    }
    fclose(fp);

    if (found && end > start) {
        baseOut = start;
        sizeOut = end - start;
        return true;
    }
    return false;
}

uintptr_t FindPattern(uintptr_t start, size_t length, const char* pattern, const char* mask) {
    size_t patLen = strlen(mask);
    if (length < patLen) return 0;

    const uint8_t* data = reinterpret_cast<const uint8_t*>(start);
    for (size_t i = 0; i <= length - patLen; i++) {
        bool match = true;
        for (size_t j = 0; j < patLen; j++) {
            if (mask[j] == 'x' && data[i + j] != static_cast<uint8_t>(pattern[j])) {
                match = false;
                break;
            }
        }
        if (match) return start + i;
    }
    return 0;
}

bool WriteMemorySafe(uintptr_t address, const void* bytes, size_t len) {
    if (address == 0) return false;
    uintptr_t pageSize = sysconf(_SC_PAGESIZE);
    uintptr_t pageStart = address & ~(pageSize - 1);
    size_t protectLen = ((address + len - pageStart + pageSize - 1) / pageSize) * pageSize;

    if (mprotect(reinterpret_cast<void*>(pageStart), protectLen, PROT_READ | PROT_WRITE | PROT_EXEC) != 0) {
        return false;
    }
    memcpy(reinterpret_cast<void*>(address), bytes, len);
    __builtin___clear_cache(reinterpret_cast<char*>(address), reinterpret_cast<char*>(address + len));
    return true;
}

void ApplyFelixPatches() {
    if (g_LibBase == 0) return;

#if defined(__aarch64__)
    const uint8_t arm64Ret[4] = { 0xC0, 0x03, 0x5F, 0xD6 };
    const uint8_t arm64Nop[4] = { 0x1F, 0x20, 0x03, 0xD5 };

    if (g_GodMode) {
        uintptr_t addr = FindPattern(g_LibBase, g_LibSize, "\xFD\x7B\xBF\xA9\xFD\x03\x00\x91\x00\x00\x00\x00\xE0\x03\x00\xAA", "xxxxxxxx????xxxx");
        if (addr) WriteMemorySafe(addr, arm64Ret, 4);
    }
    if (g_OneHitKill) {
        uintptr_t addr = FindPattern(g_LibBase, g_LibSize, "\x00\x00\x40\xBD\x00\x00\x20\x1E", "xx?xxx?x");
        if (addr) WriteMemorySafe(addr, arm64Nop, 4);
    }
#else
    const uint8_t arm32Ret[4] = { 0x1E, 0xFF, 0x2F, 0xE1 };
    if (g_GodMode) {
        uintptr_t addr = FindPattern(g_LibBase, g_LibSize, "\xF0\x4F\x2D\xE9\x1C\xB0\x8D\xE2", "xxxxxxxx");
        if (addr) WriteMemorySafe(addr, arm32Ret, 4);
    }
#endif
}

extern "C" JNIEXPORT void JNICALL
Java_com_felix_menu_FelixOverlay_toggleFeature(JNIEnv* env, jclass clazz, jint id, jboolean state) {
    switch (id) {
        case 1: g_GodMode     = state; LOGI("God Mode: %d", state); break;
        case 2: g_OneHitKill  = state; LOGI("One-Hit Kill: %d", state); break;
        case 3: g_FreezeEnemy = state; LOGI("Freeze Enemy: %d", state); break;
        case 4: g_HighSpeed   = state; LOGI("High Speed: %d", state); break;
    }
    ApplyFelixPatches();
}

void* FelixMainThread(void*) {
    LOGI("Felix Menu v1.0 (By fall-debug) initialized!");
    while (!FindLibraryRange("libil2cpp.so", g_LibBase, g_LibSize)) {
        sleep(1);
    }
    LOGI("libil2cpp.so ditemukan di 0x%lx (size: 0x%zx)", g_LibBase, g_LibSize);

    while (true) {
        if (g_GodMode || g_OneHitKill || g_FreezeEnemy || g_HighSpeed) {
            ApplyFelixPatches();
        }
        usleep(500000);
    }
    return nullptr;
}

__attribute__((constructor))
void OnLibraryLoad() {
    pthread_t ptid;
    pthread_create(&ptid, nullptr, FelixMainThread, nullptr);
}
