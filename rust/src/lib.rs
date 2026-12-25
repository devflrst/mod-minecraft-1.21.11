use jni::objects::{JClass, JDoubleArray};
use jni::sys::jint;
use jni::JNIEnv;

// Та же математика, что и в Noise.java
fn hash(x: i32, y: i32, z: i32) -> f64 {
    let mut h = x.wrapping_mul(374761393)
        ^ y.wrapping_mul(668265263)
        ^ z.wrapping_mul(1274126177);
    h = (h ^ ((h as u32 >> 13) as i32)).wrapping_mul(1103515245);
    (h & 0x7fffffff) as f64 / 2147483647.0
}

fn lerp(t: f64, a: f64, b: f64) -> f64 { a + t * (b - a) }

fn noise(x: f64, y: f64, z: f64) -> f64 {
    let (xf, yf, zf) = (x.floor(), y.floor(), z.floor());
    let (xi, yi, zi) = (xf as i32, yf as i32, zf as i32);
    let s = |t: f64| t * t * (3.0 - 2.0 * t);
    let (u, v, w) = (s(x - xf), s(y - yf), s(z - zf));
    let c = |dx, dy, dz| hash(xi + dx, yi + dy, zi + dz);
    lerp(w,
        lerp(v, lerp(u, c(0, 0, 0), c(1, 0, 0)), lerp(u, c(0, 1, 0), c(1, 1, 0))),
        lerp(v, lerp(u, c(0, 0, 1), c(1, 0, 1)), lerp(u, c(0, 1, 1), c(1, 1, 1))))
}

#[no_mangle]
pub extern "system" fn Java_com_example_rustmod_Noise_fillNative(
    mut env: JNIEnv, _class: JClass, out: JDoubleArray, chunk_x: jint, chunk_z: jint,
) {
    let mut buf = vec![0.0f64; 16 * 384 * 16];
    let mut i = 0;
    for y in 0..384 {
        for z in 0..16 {
            for x in 0..16 {
                let (mut sum, mut freq, mut amp) = (0.0, 1.0 / 64.0, 1.0);
                for _ in 0..4 {
                    sum += amp * noise(
                        (chunk_x * 16 + x) as f64 * freq,
                        y as f64 * freq,
                        (chunk_z * 16 + z) as f64 * freq);
                    freq *= 2.0;
                    amp *= 0.5;
                }
                buf[i] = sum;
                i += 1;
            }
        }
    }
    // Одна передача всего массива: частые вызовы JNI съели бы выигрыш
    if let Err(e) = env.set_double_array_region(&out, 0, &buf) {
        let _ = env.throw_new("java/lang/RuntimeException", e.to_string());
    }
}
