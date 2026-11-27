#include "pm.h"

#define FLD(n, a, b, k) ((n)->field[(((size_t)(a) * (n)->fw + (size_t)(b)) * 3) + (k)])

static unsigned int g_rng_seed = 0x9e3779b9u;

void pm_seed_rng(unsigned int seed)
{
    g_rng_seed = seed ? seed : 1u;
}

static inline unsigned int rnext(unsigned int *st)
{
    *st = *st * 1664525u + 1013904223u;
    return (*st >> 8);
}

float *pm_sim_table = NULL;

static void init_sim(void)
{
    if (pm_sim_table) return;
    static const double base[11] = {1.0, 0.99, 0.96, 0.83, 0.38, 0.11,
                                    0.02, 0.005, 0.0006, 0.0001, 0};
    int len = PM_DSCALE + 1;
    pm_sim_table = (float *)calloc((size_t)len, sizeof(float));
    if (!pm_sim_table) return;
    for (int i = 0; i < len; i++) {
        double t = (double)i / len;
        int j = (int)(100 * t);
        int k = j + 1;
        double vj = (j < 11) ? base[j] : 0;
        double vk = (k < 11) ? base[k] : 0;
        pm_sim_table[i] = (float)(vj + (100 * t - j) * (vk - vj));
    }
}

static inline float sim_of(int dp)
{
    if (!pm_sim_table) return 0.f;
    if (dp < 0) dp = 0;
    if (dp > PM_DSCALE) dp = PM_DSCALE;
    return pm_sim_table[dp];
}

static inline int dist_patch(const PmImage *src, int xs, int ys, const PmImage *tgt,
                             int xt, int yt, int S)
{
    const int sw = src->w, sh = src->h;
    const int tw = tgt->w, th = tgt->h;
    const int ss = sw * 3, ts = tw * 3;
    const float ssdmax = 9.0f * 255.0f * 255.0f;
    float distance = 0.f, wsum = 0.f;

    for (int dy = -S; dy <= S; ++dy) {
        for (int dx = -S; dx <= S; ++dx) {
            int xks = xs + dx, yks = ys + dy;
            int xkt = xt + dx, ykt = yt + dy;
            wsum++;

            if (xks < 1 || xks >= sh - 1) { distance++; continue; }
            if (yks < 1 || yks >= sw - 1) { distance++; continue; }
            if (src->mask[xks * sw + yks]) { distance++; continue; }
            if (xkt < 1 || xkt >= th - 1) { distance++; continue; }
            if (ykt < 1 || ykt >= tw - 1) { distance++; continue; }
            if (tgt->mask[xkt * tw + ykt]) { distance++; continue; }

            const uint8_t *sp = src->rgb + (size_t)xks * ss + (size_t)yks * 3;
            const uint8_t *tp = tgt->rgb + (size_t)xkt * ts + (size_t)ykt * 3;
            float ssd = 0.f;
            for (int band = 0; band < 3; ++band) {
                float dv = (float)sp[band] - (float)tp[band];

                float dgx = ((float)(sp[ss + band] - sp[-ss + band]) -
                             (float)(tp[ts + band] - tp[-ts + band])) * 0.5f;
                float dgy = ((float)(sp[3 + band] - sp[-3 + band]) -
                             (float)(tp[3 + band] - tp[-3 + band])) * 0.5f;
                ssd += dv * dv + dgx * dgx + dgy * dgy;
            }
            distance += ssd / ssdmax;
        }
    }
    int res = (int)(PM_DSCALE * distance / wsum);
    if (res < 0) return 0;
    if (res > PM_DSCALE) return PM_DSCALE;
    return res;
}

PmNNF *pm_nnf_new(PmImage *in, PmImage *out, int S)
{
    PmNNF *n = (PmNNF *)calloc(1, sizeof(PmNNF));
    if (!n) return NULL;
    n->input = in;
    n->output = out;
    n->S = S;
    n->fh = in->h;
    n->fw = in->w;
    n->field = (int *)calloc((size_t)n->fh * n->fw * 3 + 8, sizeof(int));
    if (!n->field) {
        free(n);
        return NULL;
    }
    return n;
}

void pm_nnf_free(PmNNF *n)
{
    if (!n) return;
    free(n->field);
    free(n);
}

static void nnf_init_dist(PmNNF *n)
{
    unsigned int st = g_rng_seed;
    for (int x = 0; x < n->fh; ++x) {
        for (int y = 0; y < n->fw; ++y) {
            int xp = FLD(n, x, y, 0), yp = FLD(n, x, y, 1);
            int d = dist_patch(n->input, x, y, n->output, xp, yp, n->S);
            int retry = 0;
            while (d == PM_DSCALE && retry < 20) {
                xp = (int)(rnext(&st) % (unsigned)n->output->h) + 1;
                yp = (int)(rnext(&st) % (unsigned)n->output->w) + 1;
                d = dist_patch(n->input, x, y, n->output, xp, yp, n->S);
                retry++;
            }
            FLD(n, x, y, 0) = xp;
            FLD(n, x, y, 1) = yp;
            FLD(n, x, y, 2) = d;
        }
    }
}

void pm_nnf_randomize(PmNNF *n)
{
    init_sim();
    unsigned int st = g_rng_seed;
    for (int x = 0; x < n->fh; ++x) {
        for (int y = 0; y < n->fw; ++y) {
            FLD(n, x, y, 0) = (int)(rnext(&st) % (unsigned)n->output->h) + 1;
            FLD(n, x, y, 1) = (int)(rnext(&st) % (unsigned)n->output->w) + 1;
            FLD(n, x, y, 2) = PM_DSCALE;
        }
    }
    nnf_init_dist(n);
}

void pm_nnf_from(PmNNF *n, const PmNNF *o)
{
    init_sim();
    int fx = n->fh / o->fh;
    int fy = n->fw / o->fw;
    if (fx < 1) fx = 1;
    if (fy < 1) fy = 1;
    for (int x = 0; x < n->fh; ++x) {
        int xlow = x / fx;
        if (xlow > o->fh - 1) xlow = o->fh - 1;
        for (int y = 0; y < n->fw; ++y) {
            int ylow = y / fy;
            if (ylow > o->fw - 1) ylow = o->fw - 1;
            FLD(n, x, y, 0) = FLD(o, xlow, ylow, 0) * fx;
            FLD(n, x, y, 1) = FLD(o, xlow, ylow, 1) * fy;
            FLD(n, x, y, 2) = PM_DSCALE;
        }
    }
    nnf_init_dist(n);
}

static inline void minimize_link(PmNNF *n, int x, int y, int dir, unsigned int *st)
{
    int xp, yp, dp;
    int xpi, ypi;

    int xd = x - dir;
    if (xd >= 0 && xd < n->fh) {
        xp = FLD(n, xd, y, 0) + dir;
        yp = FLD(n, xd, y, 1);
        if (xp >= 0 && xp < n->output->h) {
            dp = dist_patch(n->input, x, y, n->output, xp, yp, n->S);
            if (dp < FLD(n, x, y, 2)) {
                FLD(n, x, y, 0) = xp;
                FLD(n, x, y, 1) = yp;
                FLD(n, x, y, 2) = dp;
            }
        }
    }

    int yd = y - dir;
    if (yd >= 0 && yd < n->fw) {
        xp = FLD(n, x, yd, 0);
        yp = FLD(n, x, yd, 1) + dir;
        if (yp >= 0 && yp < n->output->w) {
            dp = dist_patch(n->input, x, y, n->output, xp, yp, n->S);
            if (dp < FLD(n, x, y, 2)) {
                FLD(n, x, y, 0) = xp;
                FLD(n, x, y, 1) = yp;
                FLD(n, x, y, 2) = dp;
            }
        }
    }

    int wi = n->output->w;
    xpi = FLD(n, x, y, 0);
    ypi = FLD(n, x, y, 1);
    while (wi > 0) {
        int r1 = (int)(rnext(st) % (unsigned)(2 * wi)) - wi;
        int r2 = (int)(rnext(st) % (unsigned)(2 * wi)) - wi;
        xp = xpi + r1;
        yp = ypi + r2;
        if (xp < 0) xp = 0;
        if (xp > n->output->h - 1) xp = n->output->h - 1;
        if (yp < 0) yp = 0;
        if (yp > n->output->w - 1) yp = n->output->w - 1;
        dp = dist_patch(n->input, x, y, n->output, xp, yp, n->S);
        if (dp < FLD(n, x, y, 2)) {
            FLD(n, x, y, 0) = xp;
            FLD(n, x, y, 1) = yp;
            FLD(n, x, y, 2) = dp;
        }
        wi /= 2;
    }
}

typedef struct {
    PmNNF *n;
    int dir;
    const uint8_t *active;
    int W;
    unsigned int rng[8];
} ScanCtx;

static void scan_band(void *vp, int idx, int x0, int x1)
{
    ScanCtx *c = (ScanCtx *)vp;
    PmNNF *n = c->n;
    const int activeW = c->W;
    unsigned int st = c->rng[idx];
    if (c->dir > 0) {
        for (int x = x0; x < x1; ++x) {
            for (int y = 0; y < n->fw; ++y) {

                if (!c->active[(size_t)x * activeW + y]) continue;
                if (FLD(n, x, y, 2) > 0) minimize_link(n, x, y, +1, &st);
            }
        }
    } else {

        for (int x = x1 - 1; x >= x0; --x) {
            for (int y = n->fw - 1; y >= 0; --y) {
                if (!c->active[(size_t)x * activeW + y]) continue;
                if (FLD(n, x, y, 2) > 0) minimize_link(n, x, y, -1, &st);
            }
        }
    }
    c->rng[idx] = st;
}

void pm_nnf_minimize(PmNNF *n, int pass, int threads, PmImage *maskRef)
{
    if (!maskRef) maskRef = n->input;
    pm_image_build_active(maskRef, n->S);
    ScanCtx ctx;
    ctx.n = n;
    ctx.active = maskRef->active;
    ctx.W = maskRef->w;
    for (int i = 0; i < 8; i++) ctx.rng[i] = g_rng_seed + (unsigned)i * 2654435761u;
    if (!ctx.active) return;

    int par = (threads > 1 && (long)n->fw * n->fh >= 120000) ? threads : 1;
    for (int i = 0; i < pass; i++) {
        ctx.dir = +1;
        pm_parallel_rows(n->fh, par, scan_band, &ctx);
        ctx.dir = -1;
        pm_parallel_rows(n->fh, par, scan_band, &ctx);
    }
}
