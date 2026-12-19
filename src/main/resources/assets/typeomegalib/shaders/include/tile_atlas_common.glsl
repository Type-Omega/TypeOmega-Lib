// Isolated mip-chain sampling per 64x64 tile in a 384x256 atlas (prevents UV bleeding across tile borders).
vec3 sampleTileMip(sampler2D atlas, int tile, vec2 uv, int level) {
    int size = 64 >> level;
    ivec2 origin = level == 0 ? ivec2(0) : ivec2(256, 256 - 8 * size);
    ivec2 pixel = (ivec2(tile % 4, tile / 4) * size) + ivec2(floor(fract(uv) * float(size)));
    return texelFetch(atlas, origin + pixel, 0).rgb;
}

vec3 sampleTileAtlas(sampler2D atlas, int tile, vec2 uv) {
    vec2 dx = dFdx(uv) * 64.0;
    vec2 dy = dFdy(uv) * 64.0;
    float lod = clamp(0.5 * log2(max(1.0, max(dot(dx, dx), dot(dy, dy)))), 0.0, 6.0);
    int lo = int(lod);
    int hi = min(6, lo + 1);
    return mix(sampleTileMip(atlas, tile, uv, lo), sampleTileMip(atlas, tile, uv, hi), fract(lod));
}
