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

struct Settings {
    std::string input;
    std::string output;
    std::string param;
    std::string weights;
    int scale = 4;
    int tile = 256;
    int overlap = 16;
    int threads = 2;
};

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
    Settings settings;
    if (!parse(argc, argv, settings)) {
        fprintf(stderr, "usage: -i input -o output -m param -w bin [-s scale] [-t tile] [-v overlap] [-j threads]\n");
        return 2;
    }
    if (settings.scale < 1) settings.scale = 1;

    int width = 0;
    int height = 0;
    int channels = 0;
    unsigned char* source = stbi_load(settings.input.c_str(), &width, &height, &channels, 4);
    if (source == nullptr) {
        fprintf(stderr, "failed to load input %s\n", settings.input.c_str());
        return 3;
    }

    ncnn::Net net;
    net.opt.num_threads = settings.threads > 0 ? settings.threads : 1;
    net.opt.use_packing_layout = true;
    net.opt.use_fp16_packed = true;
    net.opt.use_fp16_storage = true;
    net.opt.use_fp16_arithmetic = false;
    net.opt.lightmode = true;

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

    const std::string inputName = firstName(net.input_names(), "input");
    const std::string outputName = firstName(net.output_names(), "output");

    const int outWidth = width * settings.scale;
    const int outHeight = height * settings.scale;
    const size_t outBytes = static_cast<size_t>(outWidth) * outHeight * 4;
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
    const int stride = outWidth * 4;
    const float norm[3] = {1.f / 255.f, 1.f / 255.f, 1.f / 255.f};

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
                    source, ncnn::Mat::PIXEL_RGBA, width, height, left, top, tileWidth, tileHeight);
            input.substract_mean_normalize(nullptr, norm);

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

            unsigned char* destination = target +
                    static_cast<size_t>(top * settings.scale) * stride +
                    static_cast<size_t>(left * settings.scale) * 4;
            output.to_pixels(destination, ncnn::Mat::PIXEL_RGBA, stride);

            done++;
            report(done, total);
        }
    }

    if (code == 0) {
        if (endsWith(settings.output, ".jpg") || endsWith(settings.output, ".jpeg")) {
            code = stbi_write_jpg(settings.output.c_str(), outWidth, outHeight, 4, target, 95) == 0 ? 9 : 0;
        } else {
            code = stbi_write_png(settings.output.c_str(), outWidth, outHeight, 4, target, stride) == 0 ? 9 : 0;
        }
        if (code != 0) fprintf(stderr, "failed to write output %s\n", settings.output.c_str());
    }

    free(target);
    stbi_image_free(source);
    return code;
}
