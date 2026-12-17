#![cfg(target_os = "android")]

use files::encoding::{decode, detect};
use gpui::*;
use std::{fs, path::PathBuf};

const ROOT: &str = "/storage/emulated/0";
const LIMIT: u64 = 4 * 1024 * 1024;

struct Browser {
    path: PathBuf,
    rows: Vec<SharedString>,
    folder: bool,
}

impl Browser {
    fn open(path: PathBuf) -> Self {
        let folder = path.is_dir();
        let rows = if folder { list(&path) } else { read(&path) };
        let rows = rows.unwrap_or_else(|error| vec![error.to_string()]);
        Self {
            path,
            rows: rows.into_iter().map(Into::into).collect(),
            folder,
        }
    }

    fn up(&mut self) -> bool {
        if self.path == PathBuf::from(ROOT) {
            return false;
        }
        let Some(parent) = self.path.parent() else {
            return false;
        };
        *self = Self::open(parent.into());
        true
    }
}

fn list(path: &PathBuf) -> std::io::Result<Vec<String>> {
    let mut rows = fs::read_dir(path)?
        .map(|entry| {
            let entry = entry?;
            let slash = if entry.path().is_dir() { "/" } else { "" };
            Ok(format!("{}{slash}", entry.file_name().to_string_lossy()))
        })
        .collect::<std::io::Result<Vec<_>>>()?;
    rows.sort_by_key(|name| (!name.ends_with('/'), name.to_lowercase()));
    Ok(rows)
}

fn read(path: &PathBuf) -> std::io::Result<Vec<String>> {
    if fs::metadata(path)?.len() > LIMIT {
        return Ok(vec!["File is too large".into()]);
    }
    let bytes = fs::read(path)?;
    let found = detect(&bytes);
    if found.seems_binary {
        return Ok(vec!["Binary file".into()]);
    }
    let text = decode(&bytes, found.encoding.unwrap_or("utf8"));
    Ok(text.lines().map(Into::into).collect())
}

impl Render for Browser {
    fn render(&mut self, window: &mut Window, cx: &mut Context<Self>) -> impl IntoElement {
        let safe = window.insets().safe_area;
        let rows = uniform_list(
            "rows",
            self.rows.len(),
            cx.processor(|this, range: std::ops::Range<usize>, _, cx| {
                range
                    .map(|index| {
                        let name = this.rows[index].clone();
                        div()
                            .id(index)
                            .px_3()
                            .h(px(if this.folder { 44. } else { 22. }))
                            .whitespace_nowrap()
                            .child(name.clone())
                            .on_click(cx.listener(move |this, _, _, cx| {
                                if this.folder {
                                    *this = Browser::open(this.path.join(name.as_ref()));
                                    cx.notify();
                                }
                            }))
                    })
                    .collect()
            }),
        )
        .flex_1();

        div()
            .size_full()
            .flex()
            .flex_col()
            .pt(safe.top)
            .pb(safe.bottom)
            .bg(rgb(0x1f1f1f))
            .text_color(rgb(0xcccccc))
            .child(
                div()
                    .id("path")
                    .p_3()
                    .bg(rgb(0x181818))
                    .child(self.path.display().to_string())
                    .on_click(cx.listener(|this, _, _, cx| {
                        *this = Browser::open(this.path.clone());
                        cx.notify();
                    })),
            )
            .child(rows)
    }
}

fn launch(cx: &mut App) {
    let window = cx
        .open_window(WindowOptions::default(), |_, cx| {
            cx.new(|_| Browser::open(ROOT.into()))
        })
        .expect("window");
    gpui_android::on_back(move |cx| {
        window
            .update(cx, |browser, _, cx| {
                cx.notify();
                browser.up()
            })
            .unwrap_or(false)
    });
}

gpui_android::android_main!(launch);
