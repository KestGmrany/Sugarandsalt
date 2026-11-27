#ifndef PM_H
#define PM_H

#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#define PM_DSCALE 65535

#define PM_MAX_PYR 24

extern float *pm_sim_table;

typedef struct {
    int w, h;
    uint8_t *rgb;
    uint8_t *mask;
    uint8_t *active;
} PmImage;

typedef struct {
    PmImage *input;
    PmImage *output;
    int S;
    int *field;
    int fh, fw;
} PmNNF;

PmImage *pm_image_new(int w, int h);
PmImage *pm_image_clone(const PmImage *s);
void pm_image_free(PmImage *im);
PmImage *pm_image_downsample(const PmImage *s);
PmImage *pm_image_upscale(const PmImage *s, int nw, int nh);
void pm_image_build_active(PmImage *im, int r);

PmNNF *pm_nnf_new(PmImage *in, PmImage *out, int S);
void pm_nnf_free(PmNNF *n);
void pm_nnf_randomize(PmNNF *n);
void pm_nnf_from(PmNNF *n, const PmNNF *o);

void pm_nnf_minimize(PmNNF *n, int pass, int threads, PmImage *maskRef);
void pm_seed_rng(unsigned int seed);

void pm_parallel_rows(int nrows, int threads, void (*fn)(void *, int, int, int), void *ctx);

typedef struct { double minimize, estep, mstep, cons, upscale; } PmProf;
extern PmProf pm_prof;

int pm_inpaint(uint8_t *rgb, int w, int h, uint8_t *hole, int radius, int threads);

#endif
