Lá Launcher 0.1.0 · 30/12/2026

Đây là bản phát triển độc lập cho Minecraft Java Edition. Không phải sản phẩm chính thức của Mojang, Microsoft hoặc AngelAuraMC. Minecraft thuộc các chủ sở hữu tương ứng. Bản cài không chứa game, tài khoản hay Java.

Lá Launcher uses the LGPL v3 Amethyst Android 1.1.7 codebase maintained by AngelAuraMC, derived from PojavLauncher and Boardwalk. Thanks to Trần Khánh Duy, the PojavLauncher team, AngelAuraMC and contributors. Source tag and binary input are available at https://github.com/AngelAuraMC/Amethyst-Android/tree/1.1.7 and https://github.com/AngelAuraMC/Amethyst-Android/releases/tag/1.1.7.

Changes in this distribution include the Rust launch policy and pixel artwork, Vietnamese Android UI, Java runtime pinning and download workflow, per-version settings and saves, a smaller initial heap, restricted platform permissions, removal of account debug logging, and build changes for a single architecture. Java sources are compiled from source. The native libraries, controls and LWJGL compatibility assets are selected from the corresponding upstream release. No upstream application DEX is used. See LICENSE and COPYING for GNU LGPL v3 and GNU GPL v3. The accompanying source archive includes scripts for rebuilding and replacing components. Individual library notices are under assets/licenses.

OpenJDK Mobile runtime source and downloads
https://github.com/AngelAuraMC/angelauramc-openjdk-build

Rust JNI bindings use jni-sys 0.3.0 under MIT or Apache-2.0. AndroidX, Gradle, JNA, XZ for Java, Gson, Commons and other dependencies retain their respective licenses.
