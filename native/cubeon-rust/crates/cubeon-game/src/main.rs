//! Cubeon: native Rust client for Minecraft Java Edition 26.3 gameplay.
#![forbid(unsafe_code)]

/// Identifies this executable as the game for launcher imports. `main` reads it so the
/// linker keeps it; it carries neither an API version nor a per-build id.
static GAME_IDENTITY: [u8; cubeon_mod_package::game_identity::MARK.len()] =
    cubeon_mod_package::game_identity::MARK;

fn main() {
    cubeon_guest_stack::run_main(|| {
        std::hint::black_box(&GAME_IDENTITY);
        cubeon_game::set_icon_png(cubeon_theme::GAME_ICON_PNG);
        cubeon_game::main();
    });
}
