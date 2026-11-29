//! Allocation-free implementation of Utilities.applyAlphaInvert. JNI and bitmap ownership stay in C++.
#![cfg_attr(not(test), no_std)]

use core::{num::NonZeroUsize, slice};

fn span(width: usize, height: usize, stride: usize, bpp: usize) -> Option<usize> {
    let row = width.checked_mul(bpp)?;
    if row == 0 || row > stride {
        return None;
    }
    let len = height
        .checked_sub(1)?
        .checked_mul(stride)?
        .checked_add(row)?;
    (len <= isize::MAX as usize).then_some(len)
}

fn invert<const BPP: usize>(
    src: &[u8],
    dst: &mut [u8],
    width: usize,
    si: NonZeroUsize,
    so: NonZeroUsize,
    lut: &[[u8; 4]; 256],
) {
    for (input, output) in src.chunks(si.get()).zip(dst.chunks_mut(so.get())) {
        let alphas = input.iter().skip(BPP - 1).step_by(BPP);
        for (&alpha, pixel) in alphas.zip(output.chunks_exact_mut(4)).take(width) {
            pixel.copy_from_slice(&lut[alpha as usize]);
        }
    }
}

/// # Safety
/// Both pointers must refer to locked bitmaps with the indicated dimensions and strides.
/// The destination must be writable and neither buffer may be modified elsewhere during the call.
#[no_mangle]
pub unsafe extern "C" fn cg_alpha_invert(
    src: *const u8,
    dst: *mut u8,
    width: u32,
    height: u32,
    si: u32,
    so: u32,
    bpp: u32,
    intensity: i32,
) -> bool {
    let (w, h, si, so) = (width as usize, height as usize, si as usize, so as usize);
    if !matches!(bpp, 1 | 4) || src.is_null() || dst.is_null() {
        return false;
    }
    let (Some(si), Some(so)) = (NonZeroUsize::new(si), NonZeroUsize::new(so)) else {
        return false;
    };
    let Some(src_len) = span(w, h, si.get(), bpp as usize) else {
        return false;
    };
    let Some(dst_len) = span(w, h, so.get(), 4) else {
        return false;
    };
    let Some(src_end) = (src as usize).checked_add(src_len) else {
        return false;
    };
    let Some(dst_end) = (dst as usize).checked_add(dst_len) else {
        return false;
    };
    if (src as usize) < dst_end && (dst as usize) < src_end {
        return false;
    }

    // Lengths and non-overlap checked above. Neither slice outlives the JNI pixel locks.
    let src = unsafe { slice::from_raw_parts(src, src_len) };
    let dst = unsafe { slice::from_raw_parts_mut(dst, dst_len) };
    let lut = core::array::from_fn(|a| {
        let v = (255 - a as i64 * intensity as i64 / 255).clamp(0, 255) as u8;
        [0, 0, 0, v]
    });
    if bpp == 1 {
        invert::<1>(src, dst, w, si, so, &lut);
    } else {
        invert::<4>(src, dst, w, si, so, &lut);
    }
    true
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn matches_cpp_formula_for_both_formats_and_leaves_padding_alone() {
        for bpp in [1, 4] {
            let (w, h) = (128, 2);
            let (si, so) = (w * bpp + 3, w * 4 + 5);
            let mut src = vec![99u8; h * si];
            for a in 0..256 {
                src[a / w * si + a % w * bpp + bpp - 1] = a as u8;
            }
            for intensity in [i32::MIN, -1, 0, 1, 127, 255, 256, i32::MAX] {
                let mut dst = vec![77u8; h * so];
                let mut expected = dst.clone();
                for a in 0..256 {
                    let i = a / w * so + a % w * 4;
                    expected[i..i + 4].copy_from_slice(&[
                        0,
                        0,
                        0,
                        (255 - a as i64 * intensity as i64 / 255).clamp(0, 255) as u8,
                    ]);
                }
                assert!(unsafe {
                    cg_alpha_invert(
                        src.as_ptr(),
                        dst.as_mut_ptr(),
                        w as _,
                        h as _,
                        si as _,
                        so as _,
                        bpp as _,
                        intensity,
                    )
                });
                assert_eq!(dst, expected);
            }
        }
    }

    #[test]
    fn rejects_invalid_layouts_before_touching_pixels() {
        let src = [1u8; 8];
        let mut dst = [2u8; 8];
        unsafe {
            assert!(!cg_alpha_invert(
                src.as_ptr(),
                dst.as_mut_ptr(),
                2,
                0,
                2,
                8,
                1,
                255
            ));
            assert!(!cg_alpha_invert(
                src.as_ptr(),
                dst.as_mut_ptr(),
                2,
                1,
                2,
                7,
                1,
                255
            ));
            assert!(!cg_alpha_invert(
                dst.as_ptr(),
                dst.as_mut_ptr(),
                2,
                1,
                2,
                8,
                1,
                255
            ));
        }
        assert_eq!(dst, [2; 8]);
    }
}
