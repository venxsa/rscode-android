use gpui::{div, prelude::*, px, svg, Context, Div};

use super::{layout::Part, Workbench};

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
        let idle = self.color("activityBar.inactiveForeground");
        let selected = self.color("modernActivityBarItem.activeForeground");
        let side_bar_open = self.is_part_visible(Part::SideBar);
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
            let view_item = command.starts_with("workbench.view.");
            let panel_item = command.ends_with("toggleTerminal");
            let active = (panel_item && self.is_part_visible(Part::Panel)) || view_item && side_bar_open && self.compact_activity_view(command) == self.side_bar_view;
            let foreground = if active { selected } else { idle };
            div()
                .id(command)
                .flex()
                .flex_col()
                .flex_1()
                .items_center()
                .justify_center()
                .gap(px(3.))
                .text_color(foreground)
                .relative()
                .child(div().absolute().top_0().h(px(3.)).w(px(36.)).rounded_b(px(2.)).when(active, |bar| bar.bg(selected)))
                .child(svg().external_path(self.codicon_svg(icon)).size(px(24.)).text_color(foreground))
                .child(div().text_size(px(11.)).child(label))
                .on_click(cx.listener(move |workbench, _, window, cx| {
                    if panel_item {
                        if workbench.is_part_visible(Part::SideBar) {
                            workbench.set_part_hidden(Part::SideBar, true, cx);
                        }
                        drop(workbench.execute_command(command, Vec::new(), window, cx));
                    } else if active && view_item {
                        drop(workbench.execute_command("workbench.action.closeSidebar", Vec::new(), window, cx));
                    } else {
                        drop(workbench.execute_command(command, Vec::new(), window, cx));
                        if view_item {
                            workbench.set_part_hidden(Part::Panel, true, cx);
                            workbench.resize_part(Part::SideBar, f32::from(window.viewport_size().width));
                            cx.notify();
                        }
                    }
                }))
        })))
    }
}
