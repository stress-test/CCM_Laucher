// Original pixel panorama, rasterised once at 320×160. No texture downloads.
struct Scene(Vec<u32>);
fn mix(a: u32, b: u32, n: i32) -> u32 {
    let n = n.clamp(0, 100) as u32;
    let f = |k: u32| (((a >> k) & 255) * (100 - n) + ((b >> k) & 255) * n) / 100;
    0xff000000 | (f(16) << 16) | (f(8) << 8) | f(0)
}
fn noise(x: i32, y: i32) -> i32 {
    let n = (x as u32).wrapping_mul(14771) ^ (y as u32).wrapping_mul(961748941);
    ((n ^ (n >> 10)).wrapping_mul(0x9e3779b1) >> 24) as i32
}
impl Scene {
    fn rect(&mut self, x: i32, y: i32, w: i32, h: i32, c: u32) {
        let a = x.clamp(0, 320) as usize;
        let b = (x + w).clamp(0, 320) as usize;
        if b <= a {
            return;
        }
        for row in y.clamp(0, 160)..(y + h).clamp(0, 160) {
            let i = row as usize * 320;
            self.0[i + a..i + b].fill(c | 0xff000000);
        }
    }
    fn pine(&mut self, x: i32, y: i32, h: i32, c: u32, d: u32) {
        self.rect(x - h / 40, y - h, h / 20 + 1, h, c);
        for k in 0..(h * 9 / 10) {
            let b = h / 5 + 1;
            let r = (k / 8 + (k % b) * 2 / 5).max(0);
            self.rect(x - r, y - h + k, 2 * r + 1, 1, c);
            self.rect(x - r, y - h + k, r / 2, 1, d);
        }
    }
}
pub fn paint() -> Vec<u32> {
    let mut s = Scene(vec![0; 320 * 160]);
    for y in 0..107 {
        let c = if y < 53 {
            mix(0x388caa, 0xfbe4b1, y * 100 / 53)
        } else {
            mix(0xfbe4b1, 0xffac64, (y - 53) * 2)
        };
        for x in 0..320 {
            let r = (x - 210) * (x - 210) + (y - 51) * (y - 51);
            s.rect(x, y, 1, 1, mix(c, 0xffdb79, 52 - r / 38));
        }
    }
    for y in -17..=17 {
        for x in -17..=17 {
            if x * x + y * y < 285 {
                s.rect(210 + x, 51 + y, 1, 1, 0xfffac8)
            }
        }
    }
    for (x, y, w) in [
        (1, 39, 69),
        (51, 22, 32),
        (105, 49, 43),
        (126, 35, 58),
        (232, 28, 74),
        (272, 34, 65),
        (184, 59, 44),
        (80, 53, 55),
    ] {
        s.rect(x, y, w, 2, 0xffefca);
        s.rect(x + w / 4, y - 3, w / 2, 3, 0xffefca);
        s.rect(x + w / 3, y - 5, w / 3, 2, 0xffefca);
        s.rect(x + w / 7, y + 2, w, 1, 0xffcc94);
    }
    for layer in 0..3 {
        let dark = [0xa08e8d, 0x536e76, 0x27545a][layer];
        let light = [0xd5a78e, 0x739285, 0x487963][layer];
        for x in 0i32..320 {
            let v = x / 3 * 3;
            let peaks: &[(i32, i32)] = match layer {
                0 => &[
                    (0, 39),
                    (69, 43),
                    (112, 55),
                    (145, 35),
                    (166, 54),
                    (256, 31),
                    (300, 52),
                ],
                1 => &[(8, 59), (68, 52), (114, 75), (278, 53), (318, 44)],
                _ => &[(0, 58), (38, 72), (89, 86), (263, 80), (312, 55)],
            };
            let (top, side) = peaks
                .iter()
                .map(|(k, t)| (t + (v - k).abs() * 2 / 3, v < *k))
                .min()
                .unwrap();
            let top = (top + noise(v, layer as i32) / 52).min(103);
            let col = if side ^ (v < 190) { light } else { dark };
            s.rect(x, top, 1, 109 - top, col);
            if layer == 0 && top < 53 {
                s.rect(
                    x,
                    top,
                    1,
                    (53 - top) / 2 + noise(v, 9) % 4,
                    if side { 0xf9dfbf } else { 0xffefd6 },
                )
            }
            if layer > 0 && x % 4 == 0 {
                s.pine(x, top + 6, 8 + noise(x, top) % 13, dark, light)
            }
        }
    }
    for y in 102..160 {
        let col = mix(0x96cdaf, 0x175465, (y - 102) * 2);
        s.rect(0, y, 320, 1, col);
        for i in 0..22 {
            let x = noise(i, y) * 5 / 4;
            s.rect(
                x,
                y,
                noise(y, i) % 16 + 1,
                1,
                if (x - 201).abs() < 12 {
                    0xffedac
                } else {
                    mix(col, 0xf4db95, noise(x, y) % 50)
                },
            );
        }
    }
    for x in 0..320 {
        let side = x > 154;
        let depth = if side { x - 225 } else { 117 - x };
        if depth >= 0 {
            let top = if side {
                103 - (x - 225) / 23
            } else {
                99 - (117 - x) / 12
            };
            s.rect(x, top, 1, 9 + noise(x / 7, 8) % 6, 0x243e3e);
            s.rect(x, top - 1, 1, 4, 0x659156);
            s.rect(x, top - 2, 1, 2, 0xb4c268);
            if x % 9 == 0 && (!side || x > 280) {
                s.pine(x, top, 18 + noise(x, 7) % 28, 0x123f3c, 0x286051)
            }
        }
    }
    // Warm windows, a stepped roof and a short dock.
    s.rect(200, 108, 51, 3, 0x734336);
    for x in [201, 219, 239] {
        s.rect(x, 109, 2, 8, 0x422e2c)
    }
    s.rect(242, 85, 34, 16, 0x743b2b);
    s.rect(242, 85, 18, 16, 0xbe6b32);
    for y in (88..101).step_by(3) {
        s.rect(243, y, 32, 1, 0x93442d)
    }
    s.rect(266, 68, 5, 12, 0x6e4240);
    for i in 0..13 {
        s.rect(250 - i, 74 + i, 2 * i + 1, 1, 0xd68442);
        s.rect(250 + i, 74 + i, 18, 1, 0x5a3641);
        s.rect(248 - i, 74 + i, 4, 1, 0xffbf5d);
        s.rect(250 + i, 74 + i, 3, 1, 0x8d4432);
    }
    for x in [245, 263, 270] {
        s.rect(x, 90, 5, 7, 0x46232b);
        s.rect(x + 1, 91, 3, 5, 0xffdb60)
    }
    s.rect(252, 90, 5, 11, 0x462626);
    for i in 0..6 {
        s.rect(267 - i * 2, 64 - i * 4, 3 + i, 2, 0xf8e0b8)
    }
    for x in [0, 19, 38, 55, 284, 303, 319] {
        s.pine(x, 121, 59 + noise(x, 5) % 62, 0x0d302e, 0x185042)
    }
    for x in 0i32..320 {
        let y = if x < 157 {
            108 + (x / 12) * 4
        } else {
            157 - (x - 217) / 3
        };
        let t = y + noise(x / 6, 45) % 6;
        s.rect(x, t, 1, 60, 0x0c2425);
        s.rect(x, t - 1, 1, 4, 0x246247);
        if x % 3 == 0 {
            s.rect(x, t - noise(x, 0) % 9, 1, 9, 0x247258)
        }
        if noise(x, 75) > 231 {
            s.rect(x, t - 4, 2, 2, 0xffad52)
        }
    }
    for (x, y) in [(104, 33), (116, 28), (122, 40), (180, 33)] {
        s.rect(x - 3, y, 2, 1, 0x345665);
        s.rect(x - 1, y + 1, 2, 1, 0x345665);
        s.rect(x + 1, y, 2, 1, 0x345665)
    }
    s.0
}
