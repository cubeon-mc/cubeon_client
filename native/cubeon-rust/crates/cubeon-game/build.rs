//! Gives the Windows executable Cubeon's icon and its stack, as cubeon-client's
//! (`packaging/windows/exe.rs`).
#[path = "../../packaging/windows/exe.rs"]
mod windows_exe;

fn main() {
    windows_exe::resources("cubeon-rust");
}
