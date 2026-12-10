#define STB_IMAGE_IMPLEMENTATION
#define STB_IMAGE_WRITE_IMPLEMENTATION

#include <algorithm>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>

#include "stb_image.h"
#include "stb_image_write.h"

#include "net.h"

namespace {

enum OptionIndex {
    OPT_THREADS = 0,
    OPT_VULKAN = 1,
    OPT_GPU_DEVICE = 2,
    OPT_FP16_PACKED = 3,
    OPT_FP16_STORAGE = 4,
    OPT_FP16_ARITHMETIC = 5,
    OPT_PACKING_LAYOUT = 6,
    OPT_BF16_STORAGE = 7,
    OPT_BF16_PACKED = 8,
    OPT_INT8_INFERENCE = 9,
    OPT_INT8_STORAGE = 10,
    OPT_INT8_PACKED = 11,
    OPT_INT8_ARITHMETIC = 12,
    OPT_WINOGRAD_CONVOLUTION = 13,
    OPT_SGEMM_CONVOLUTION = 14,
    OPT_WINOGRAD23 = 15,
    OPT_WINOGRAD43 = 16,
    OPT_WINOGRAD63 = 17,
    OPT_OPENMP_BLOCKTIME = 18,
    OPT_LOCAL_POOL_ALLOCATOR = 19,
    OPT_LIGHTMODE = 20,
    OPT_SHADER_LOCAL_MEMORY = 21,
    OPT_COOPERATIVE_MATRIX = 22,
    OPT_SUBGROUP_OPS = 23,
    OPT_WEIGHTS_IN_HOST_MEMORY = 24,
    OPT_MAPPED_MODEL_LOADING = 25,
    OPT_A53A55_KERNEL = 26,
    OPT_TENSOR_STORAGE = 27,
    OPT_FP16_UNIFORM = 28,
    OPT_INT8_UNIFORM = 29,
    OPT_INT16_PACKED = 30,
    OPT_INT16_STORAGE = 31,
    OPT_FLUSH_DENORMALS = 32,
    OPT_COUNT = 33
};

struct Settings {
    std::string input;
    std::string output;
    std::string param;
    std::string weights;
    int scale = 4;
    int tile = 256;
    int overlap = 16;
    int threads = 2;
    std::vector<int> options;
};

std::vector<int> parseInts(const std::string& value) {
    std::vector<int> values;
    size_t start = 0;
    while (start <= value.size()) {
        const size_t end = value.find(',', start);
        const std::string part = value.substr(start, end == std::string::npos ? std::string::npos : end - start);
        values.push_back(atoi(part.c_str()));
        if (end == std::string::npos) break;
        start = end + 1;
    }
    return values;
}

bool flag(const std::vector<int>& data, int index) {
    return data[index] != 0;
}

void applyOptions(ncnn::Option& opt, const std::vector<int>& data) {
    if (static_cast<int>(data.size()) < OPT_COUNT) return;
    opt.num_threads = data[OPT_THREADS] > 0 ? data[OPT_THREADS] : 1;
    opt.use_packing_layout = flag(data, OPT_PACKING_LAYOUT);
    opt.use_bf16_storage = flag(data, OPT_BF16_STORAGE);
    opt.use_bf16_packed = flag(data, OPT_BF16_PACKED);
    opt.use_fp16_packed = flag(data, OPT_FP16_PACKED);
    opt.use_fp16_storage = flag(data, OPT_FP16_STORAGE);
    opt.use_fp16_arithmetic = flag(data, OPT_FP16_ARITHMETIC);
    opt.use_int8_inference = flag(data, OPT_INT8_INFERENCE);
    opt.use_int8_storage = flag(data, OPT_INT8_STORAGE);
    opt.use_int8_packed = flag(data, OPT_INT8_PACKED);
    opt.use_int8_arithmetic = flag(data, OPT_INT8_ARITHMETIC);
    opt.use_winograd_convolution = flag(data, OPT_WINOGRAD_CONVOLUTION);
    opt.use_sgemm_convolution = flag(data, OPT_SGEMM_CONVOLUTION);
    opt.use_winograd23_convolution = flag(data, OPT_WINOGRAD23);
    opt.use_winograd43_convolution = flag(data, OPT_WINOGRAD43);
    opt.use_winograd63_convolution = flag(data, OPT_WINOGRAD63);
    opt.openmp_blocktime = data[OPT_OPENMP_BLOCKTIME];
    opt.use_local_pool_allocator = flag(data, OPT_LOCAL_POOL_ALLOCATOR);
    opt.lightmode = flag(data, OPT_LIGHTMODE);
    opt.use_shader_local_memory = flag(data, OPT_SHADER_LOCAL_MEMORY);
    opt.use_cooperative_matrix = flag(data, OPT_COOPERATIVE_MATRIX);
    opt.use_subgroup_ops = flag(data, OPT_SUBGROUP_OPS);
    opt.use_weights_in_host_memory = flag(data, OPT_WEIGHTS_IN_HOST_MEMORY);
    opt.use_mapped_model_loading = flag(data, OPT_MAPPED_MODEL_LOADING);
    opt.use_a53_a55_optimized_kernel = flag(data, OPT_A53A55_KERNEL);
    opt.use_tensor_storage = flag(data, OPT_TENSOR_STORAGE);
    opt.use_fp16_uniform = flag(data, OPT_FP16_UNIFORM);
    opt.use_int8_uniform = flag(data, OPT_INT8_UNIFORM);
    opt.use_int16_packed = flag(data, OPT_INT16_PACKED);
    opt.use_int16_storage = flag(data, OPT_INT16_STORAGE);
    const int flushDenormals = data[OPT_FLUSH_DENORMALS];
    opt.flush_denormals = static_cast<unsigned char>(
            flushDenormals < 0 ? 0 : (flushDenormals > 3 ? 3 : flushDenormals));
}

bool parse(int argc, char** argv, Settings& settings) {
    for (int i = 1; i + 1 < argc; i += 2) {
        const std::string key = argv[i];
        const std::string value = argv[i + 1];
        if (key == "-i") settings.input = value;
        else if (key == "-o") settings.output = value;
        else if (key == "-m") settings.param = value;
        else if (key == "-w") settings.weights = value;
        else if (key == "-s") settings.scale = atoi(value.c_str());
        else if (key == "-t") settings.tile = atoi(value.c_str());
        else if (key == "-v") settings.overlap = atoi(value.c_str());
        else if (key == "-j") settings.threads = atoi(value.c_str());
        else if (key == "-x") settings.options = parseInts(value);
    }
    return !settings.input.empty() && !settings.output.empty() &&
           !settings.param.empty() && !settings.weights.empty();
}

bool endsWith(const std::string& value, const char* suffix) {
    const size_t length = strlen(suffix);
    if (value.size() < length) return false;
    return value.compare(value.size() - length, length, suffix) == 0;
}

std::string firstName(const std::vector<const char*>& names, const char* fallback) {
    if (names.empty() || names[0] == nullptr) return std::string(fallback);
    return std::string(names[0]);
}

void report(int done, int total) {
    printf("PROGRESS %d %d\n", done, total);
    fflush(stdout);
}

} // namespace

int main(int argc, char** argv) {
    fprintf(stderr, "srscli start\n");
    fflush(stderr);

    Settings settings;
    if (!parse(argc, argv, settings)) {
        fprintf(stderr, "usage: -i input -o output -m param -w bin [-s scale] [-t tile] [-v overlap] [-j threads]\n");
        return 2;
    }
    if (settings.scale < 1) settings.scale = 1;

    int width = 0;
    int height = 0;
    int channels = 0;
    unsigned char* source = stbi_load(settings.input.c_str(), &width, &height, &channels, 3);
    if (source == nullptr) {
        fprintf(stderr, "failed to load input %s\n", settings.input.c_str());
        return 3;
    }

    fprintf(stderr, "input %d x %d\n", width, height);
    fflush(stderr);

    ncnn::Net net;
    if (static_cast<int>(settings.options.size()) >= OPT_COUNT) {
        applyOptions(net.opt, settings.options);
    } else {
        net.opt.use_packing_layout = true;
        net.opt.use_fp16_packed = true;
        net.opt.use_fp16_storage = true;
        net.opt.use_fp16_arithmetic = false;
        net.opt.lightmode = true;
    }
    if (settings.threads > 0) net.opt.num_threads = settings.threads;

    if (net.load_param(settings.param.c_str()) != 0) {
        fprintf(stderr, "failed to load param %s\n", settings.param.c_str());
        stbi_image_free(source);
        return 4;
    }
    if (net.load_model(settings.weights.c_str()) != 0) {
        fprintf(stderr, "failed to load weights %s\n", settings.weights.c_str());
        stbi_image_free(source);
        return 5;
    }

    fprintf(stderr, "model loaded\n");
    fflush(stderr);

    const std::string inputName = firstName(net.input_names(), "input");
    const std::string outputName = firstName(net.output_names(), "output");

    const int outWidth = width * settings.scale;
    const int outHeight = height * settings.scale;
    const size_t outBytes = static_cast<size_t>(outWidth) * outHeight * 3;
    unsigned char* target = static_cast<unsigned char*>(malloc(outBytes));
    if (target == nullptr) {
        fprintf(stderr, "out of memory for %zu bytes\n", outBytes);
        stbi_image_free(source);
        return 6;
    }
    memset(target, 0, outBytes);

    int tile = settings.tile > 0 ? settings.tile : 256;
    int overlap = settings.overlap < 0 ? 0 : settings.overlap;
    if (overlap * 2 >= tile) overlap = 0;
    int step = tile - overlap * 2;
    if (step < 16) step = 16;

    const int columns = (width + step - 1) / step;
    const int rows = (height + step - 1) / step;
    const int total = columns * rows > 0 ? columns * rows : 1;
    const int stride = outWidth * 3;

    int done = 0;
    int code = 0;
    for (int row = 0; row < rows && code == 0; row++) {
        for (int column = 0; column < columns; column++) {
            const int x = column * step;
            const int y = row * step;
            const int left = std::max(0, x - overlap);
            const int top = std::max(0, y - overlap);
            const int right = std::min(width, x + tile - overlap);
            const int bottom = std::min(height, y + tile - overlap);
            const int tileWidth = right - left;
            const int tileHeight = bottom - top;
            if (tileWidth <= 0 || tileHeight <= 0) continue;

            ncnn::Mat input = ncnn::Mat::from_pixels_roi(
                    source, ncnn::Mat::PIXEL_RGB, width, height, left, top, tileWidth, tileHeight);

            ncnn::Extractor extractor = net.create_extractor();
            if (extractor.input(inputName.c_str(), input) != 0) {
                fprintf(stderr, "failed to feed input\n");
                code = 7;
                break;
            }
            ncnn::Mat output;
            if (extractor.extract(outputName.c_str(), output) != 0 || output.empty() || output.elempack != 1) {
                fprintf(stderr, "failed to run inference\n");
                code = 8;
                break;
            }
            if (output.c != 3 || output.w != tileWidth * settings.scale || output.h != tileHeight * settings.scale) {
                fprintf(stderr, "unexpected output %d x %d x %d for tile %d x %d\n",
                        output.w, output.h, output.c, tileWidth, tileHeight);
                code = 10;
                break;
            }

            unsigned char* destination = target +
                    static_cast<size_t>(top * settings.scale) * stride +
                    static_cast<size_t>(left * settings.scale) * 3;
            output.to_pixels(destination, ncnn::Mat::PIXEL_RGB, stride);

            done++;
            report(done, total);
        }
    }

    if (code == 0) {
        if (endsWith(settings.output, ".jpg") || endsWith(settings.output, ".jpeg")) {
            code = stbi_write_jpg(settings.output.c_str(), outWidth, outHeight, 3, target, 95) == 0 ? 9 : 0;
        } else {
            code = stbi_write_png(settings.output.c_str(), outWidth, outHeight, 3, target, stride) == 0 ? 9 : 0;
        }
        if (code != 0) fprintf(stderr, "failed to write output %s\n", settings.output.c_str());
    }

    free(target);
    stbi_image_free(source);
    return code;
}
