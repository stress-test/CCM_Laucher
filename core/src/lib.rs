//! Lá Launcher. Pure launch planning shared by Android and the host tests.
mod valley;
use jni_sys::{jclass, jintArray, jstring, JNIEnv};
use std::ptr::null_mut;

const CATALOG: &[(&str, u8)] = &[
    ("1.8.9", 8),
    ("1.12.2", 8),
    ("1.16.5", 8),
    ("1.18.2", 17),
    ("1.19.4", 17),
    ("1.20.1", 17),
    ("1.20.4", 17),
    ("1.20.6", 21),
    ("1.21.1", 21),
    ("1.21.4", 21),
    ("1.21.8", 21),
    ("1.21.11", 21),
];
fn runtime(major: u8, arch: &str) -> Option<String> {
    let (hash, bytes) = match (major, arch) {
        (8, "arm64") => (
            "9a59124d9791957d55c68be664ab76831f336cf2e1e1cd4414220c6fdbf0e06d",
            28026736,
        ),
        (17, "arm64") => (
            "e162c860fe05ee4a4e4af7606437419879f6c748386a7b09fa77d10db6a64091",
            26900804,
        ),
        (21, "arm64") => (
            "8d41ec401ee59f7722df60ed991f81ad146e130452804bfdd8a05d3436f7bbfe",
            28675516,
        ),
        (8, "x86_64") => (
            "b1fbcef4965c17925894febe8216d089c6dd47b37950b5f945a89616443c1d0e",
            29132884,
        ),
        (17, "x86_64") => (
            "893e27d2aed8b40407f29fe939e2a0f193e5d55f72892a303db634b0808a2b61",
            27780012,
        ),
        (21, "x86_64") => (
            "cb88723961f5f9ad63afa1f212eb199816c27cabfd7dc66567bde1d8fb69713b",
            29662988,
        ),
        _ => return None,
    };
    let url=format!("https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/download/download_jre{major}/jre{major}-android-{arch}.tar.xz");
    Some(format!("{url}|{hash}|{bytes}"))
}
#[derive(Debug, PartialEq)]
struct Plan {
    major: u8,
    heap: u32,
    scale: u32,
    chunks: u32,
    fps: u32,
    driver: &'static str,
    cap: u32,
}
fn plan(id: &str, total: u32, mode: u32, heap: u32, scale: u32, renderer: u32) -> Option<Plan> {
    if total < 1024 || mode > 2 || renderer > 2 {
        return None;
    }
    let major = CATALOG.iter().find(|(v, _)| *v == id)?.1;
    // Leave memory for Android, the GPU and non-heap JVM allocation.
    let cap = (total / 256 * 128).clamp(512, 4096);
    let target = match major {
        8 => 1024,
        17 => 1536,
        _ => 2048,
    };
    let (mb, pct, distance, fps) = match mode {
        0 => (target * 3 / 4, 55, 4, 40),
        1 => (target, 70, 6, 60),
        _ => (target + 512, 90, 9, 90),
    };
    let heap = if heap == 0 { mb } else { heap }.clamp(512, cap);
    let scale = if scale == 0 { pct } else { scale }.clamp(40, 100);
    let chunks = distance.min(if heap <= 896 {
        4
    } else if heap <= 1536 {
        6
    } else {
        10
    });
    let driver = match renderer {
        1 => "opengles2",
        2 => "opengles_mobileglues",
        _ if major == 8 => "opengles2",
        _ => "opengles_mobileglues",
    };
    Some(Plan {
        major,
        heap,
        scale,
        chunks,
        fps,
        driver,
        cap,
    })
}
// Only replace performance options. Preserve language, key bindings and resource packs.
fn options(p: &Plan, old: &str) -> String {
    let keys = [
        "renderDistance",
        "simulationDistance",
        "maxFps",
        "graphicsMode",
        "fancyGraphics",
        "particles",
        "enableVsync",
        "entityShadows",
        "renderClouds",
    ];
    let mut text = String::with_capacity(old.len() + 256);
    for line in old.lines() {
        if line
            .split_once(':')
            .map_or(false, |(key, _)| keys.contains(&key))
        {
            continue;
        }
        text.push_str(line);
        text.push('\n');
    }
    let vals = [
        p.chunks.to_string(),
        p.chunks.clamp(5, 7).to_string(),
        p.fps.to_string(),
        "0".into(),
        "false".into(),
        "1".into(),
        "false".into(),
        "false".into(),
        "false".into(),
    ];
    for (key, val) in keys.iter().zip(vals) {
        text.push_str(key);
        text.push(':');
        text.push_str(&val);
        text.push('\n');
    }
    text
}
fn request(input: &str) -> Option<String> {
    if let Some(name) = input.strip_prefix("offline-name|") {
        return ((3..=16).contains(&name.len())
            && name.bytes().all(|c| c.is_ascii_alphanumeric() || c == b'_'))
        .then(|| name.to_owned());
    }
    let (header, body) = input.split_once('\n').unwrap_or((input, ""));
    let mut args = header.split('|');
    let cmd = args.next()?;
    if cmd == "list" {
        return Some(
            CATALOG
                .iter()
                .map(|(id, _)| *id)
                .collect::<Vec<_>>()
                .join("|"),
        );
    }
    if cmd == "next" {
        let state = args.next()?.parse::<u32>().ok()?;
        // Selected profile, valid Microsoft session, space, Java, prepared, local, installed.
        // A local profile never refreshes credentials or installs game data.
        let local = state & 32 != 0;
        return Some(
            match state {
                s if s & 1 == 0 => "login",
                s if local && s & 64 == 0 => "missing-game",
                s if local && s & 8 == 0 => "missing-java",
                s if !local && s & 2 == 0 => "refresh",
                s if s & 4 == 0 => "space",
                s if s & 8 == 0 => "runtime",
                s if local && s & 16 == 0 => "local-files",
                s if s & 16 == 0 => "files",
                _ => "play",
            }
            .into(),
        );
    }
    let id = args.next()?;
    let mut num = || args.next()?.parse::<u32>().ok();
    let p = plan(id, num()?, num()?, num()?, num()?, num()?)?;
    match cmd {
        "plan" => Some(format!(
            "{}|{}|{}|{}|{}|{}|{}|{}",
            p.major,
            p.heap,
            p.scale,
            p.chunks,
            p.fps,
            p.driver,
            p.cap,
            runtime(p.major, args.next()?)?
        )),
        "options" => Some(options(&p, body)),
        _ => None,
    }
}
// UTF-16 spans stay valid only for this call. Android copies the returned arrays.
#[no_mangle]
pub unsafe extern "system" fn Java_vn_lamine_mobile_Core_call(
    env: *mut JNIEnv,
    _: jclass,
    s: jstring,
) -> jstring {
    if s.is_null() {
        return null_mut();
    }
    let j = &**env;
    let n = (j.GetStringLength.unwrap())(env, s);
    if !(0..=1048576).contains(&n) {
        return null_mut();
    }
    let mut units = vec![0u16; n as usize];
    (j.GetStringRegion.unwrap())(env, s, 0, n, units.as_mut_ptr());
    let out = match String::from_utf16(&units).ok().and_then(|v| request(&v)) {
        Some(v) => v,
        None => return null_mut(),
    };
    let u: Vec<_> = out.encode_utf16().collect();
    (j.NewString.unwrap())(env, u.as_ptr(), u.len() as i32)
}
#[no_mangle]
pub unsafe extern "system" fn Java_vn_lamine_mobile_Core_sky(
    env: *mut JNIEnv,
    _: jclass,
) -> jintArray {
    let j = &**env;
    let pixels = valley::paint();
    let n = pixels.len() as i32;
    let a = (j.NewIntArray.unwrap())(env, n);
    if !a.is_null() {
        (j.SetIntArrayRegion.unwrap())(env, a, 0, n, pixels.as_ptr() as *const i32);
    }
    a
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn all_versions_have_verified_jre() {
        for (v, n) in CATALOG {
            for a in ["arm64", "x86_64"] {
                let result = request(&format!("plan|{v}|6144|1|0|0|0|{a}")).unwrap();
                let f: Vec<_> = result.split('|').collect();
                assert_eq!(f[0], n.to_string());
                assert_eq!(f[8].len(), 64);
                assert!(f[7].ends_with(&format!("-{a}.tar.xz")));
            }
        }
    }
    #[test]
    fn bad_input() {
        assert!(request("plan|../oops|4096|1|0|0|0|arm64").is_none());
        assert!(request("plan|1.20.1|4096|1|0|0|0|foo").is_none());
        assert!(request("plan|1.20.1|0|1|0|0|0|arm64").is_none());
    }
    #[test]
    fn bounded() {
        for m in 0..3 {
            for gb in 1..33 {
                let p = plan("1.21.1", gb * 1024, m, 9000, 200, 0).unwrap();
                assert!(p.heap <= gb * 512 && p.heap <= 4096);
                assert_eq!(p.scale, 100);
            }
        }
    }
    #[test]
    fn preserve() {
        let p = plan("1.20.1", 4096, 0, 0, 0, 1).unwrap();
        let a = options(
            &p,
            "lang:vi_vn\nkey_key.use:mouse.2\nmaxFps:120\nmaxFps:90\n",
        );
        assert_eq!(options(&p, &a), a);
        assert_eq!(a.matches("maxFps:").count(), 1);
        assert!(
            a.contains("maxFps:40")
                && a.contains("lang:vi_vn")
                && a.contains("key_key.use:mouse.2")
        );
    }
    #[test]
    fn order() {
        for (flags, state) in [
            (30, "login"),
            (1, "refresh"),
            (3, "space"),
            (7, "runtime"),
            (15, "files"),
            (31, "play"),
        ] {
            assert_eq!(request(&format!("next|{flags}")).unwrap(), state)
        }
    }
    #[test]
    fn offline_names() {
        for name in ["CCM", "L_a_2026", "0123456789abcdef"] {
            assert_eq!(
                request(&format!("offline-name|{name}")).as_deref(),
                Some(name)
            );
        }
        for name in [
            "",
            "ab",
            "0123456789abcdefg",
            "Demo.Player",
            "../A",
            "Lá1",
            "a b",
            "aba\n",
            "a|b",
        ] {
            assert!(request(&format!("offline-name|{name}")).is_none());
        }
    }
    #[test]
    fn local_never_requests_network() {
        for flags in 32..128 {
            if flags & 32 == 0 {
                continue;
            }
            let step = request(&format!("next|{flags}")).unwrap();
            assert!(matches!(
                step.as_str(),
                "login" | "missing-game" | "missing-java" | "space" | "local-files" | "play"
            ));
            assert_eq!(
                step == "play",
                flags & (1 | 4 | 8 | 16 | 64) == (1 | 4 | 8 | 16 | 64)
            );
        }
        for (flags, step) in [
            (45, "missing-game"),
            (101, "missing-java"),
            (105, "space"),
            (109, "local-files"),
            (125, "play"),
            (77, "refresh"),
            (79, "files"),
        ] {
            assert_eq!(request(&format!("next|{flags}")).unwrap(), step);
        }
    }
    #[test]
    fn scene() {
        assert_eq!(valley::paint().len(), 320 * 160)
    }
}
