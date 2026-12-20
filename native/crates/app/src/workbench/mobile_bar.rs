use gpui::{div, prelude::*, px, svg, Context, Div};

use super::Workbench;

pub(super) const HEIGHT: f32 = 60.;

const ITEMS: [(&str, &str, &str); 6] = [
    ("files", "Explorer", "workbench.view.explorer"),
    ("search", "Search", "workbench.view.search"),
    ("source-control", "Git", "workbench.view.scm"),
    ("extensions", "Extensions", "workbench.view.extensions"),
    ("terminal", "Terminal", "workbench.action.terminal.toggleTerminal"),
    ("ellipsis", "More", "workbench.action.showCommands"),
];

impl Workbench {
    pub(super) fn mobile_nav_bar(&self, cx: &mut Context<Self>) -> Option<Div> {
        if !cfg!(target_os = "android") {
            return None;
        }
        let foreground = self.color("activityBar.foreground");
        let bar = div()
            .flex()
            .flex_row()
            .w_full()
            .h(px(HEIGHT))
            .flex_none()
            .bg(self.color("activityBar.background"))
            .border_t_1()
            .border_color(self.color("panel.border"));
        Some(bar.children(ITEMS.iter().map(|&(icon, label, command)| {
            div()
                .id(command)
                .flex()
                .flex_col()
                .flex_1()
                .items_center()
                .justify_center()
                .gap(px(3.))
                .text_color(foreground)
                .child(svg().external_path(self.codicon_svg(icon)).size(px(24.)).text_color(foreground))
                .child(div().text_size(px(11.)).child(label))
                .on_click(cx.listener(move |workbench, _, window, cx| {
                    drop(workbench.execute_command(command, Vec::new(), window, cx));
                }))
        })))
    }
}
