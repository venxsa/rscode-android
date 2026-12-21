use gpui::{div, prelude::*, px, svg, Context, Div};

use super::{layout::Part, Workbench};

pub(super) const HEIGHT: f32 = 60.;

const ITEMS: [(&str, &str, &str); 6] = [
    ("files", "Explorer", "workbench.view.explorer"),
    ("search", "Search", "workbench.view.search"),
    ("source-control", "Git", "workbench.view.scm"),
    ("extensions", "Extensions", "workbench.view.extensions"),
    ("terminal", "Terminal", "workbench.action.terminal.toggleTerminal"),
    ("ellipsis", "More", "mobile.menu"),
];

const TILES: [(&str, &str, &str); 10] = [
    ("folder-opened", "Open Folder", "workbench.action.files.openFolder"),
    ("go-to-file", "Open File", "workbench.action.files.openFile"),
    ("new-file", "New File", "workbench.action.files.newUntitledFile"),
    ("save", "Save", "workbench.action.files.save"),
    ("repo-clone", "Clone Repository", "git.clone"),
    ("terminal", "New Terminal", "workbench.action.terminal.new"),
    ("search", "Go to File", "workbench.action.quickOpen"),
    ("terminal-cmd", "All Commands", "workbench.action.showCommands"),
    ("extensions", "Extensions", "workbench.view.extensions"),
    ("settings-gear", "Settings", "workbench.action.openSettings"),
];

impl Workbench {
    pub(super) fn mobile_menu_sheet(&self, cx: &mut Context<Self>) -> Option<gpui::Stateful<Div>> {
        if !cfg!(target_os = "android") || !self.mobile_menu_open {
            return None;
        }
        let foreground = self.color("foreground");
        let tile_background = self.color("toolbar.hoverBackground");
        let sheet = div()
            .absolute()
            .bottom_0()
            .left_0()
            .right_0()
            .flex()
            .flex_row()
            .flex_wrap()
            .p(px(12.))
            .gap(px(10.))
            .pb(px(HEIGHT + 12.))
            .bg(self.color("editorWidget.background"))
            .border_t_1()
            .border_color(self.color("panel.border"))
            .rounded_t(px(14.))
            .children(TILES.iter().map(|&(icon, label, command)| {
                div()
                    .id(command)
                    .flex()
                    .flex_col()
                    .items_center()
                    .justify_center()
                    .gap(px(6.))
                    .w(px(150.))
                    .flex_grow(1.)
                    .h(px(84.))
                    .rounded(px(10.))
                    .bg(tile_background)
                    .text_color(foreground)
                    .child(svg().external_path(self.codicon_svg(icon)).size(px(28.)).text_color(foreground))
                    .child(div().text_size(px(13.)).child(label))
                    .on_click(cx.listener(move |workbench, _, window, cx| {
                        workbench.mobile_menu_open = false;
                        drop(workbench.execute_command(command, Vec::new(), window, cx));
                        cx.notify();
                    }))
            }));
        Some(
            div()
                .id("mobile-menu-backdrop")
                .absolute()
                .size_full()
                .bg(gpui::black().opacity(0.45))
                .on_click(cx.listener(|workbench, _, _, cx| {
                    workbench.mobile_menu_open = false;
                    cx.notify();
                }))
                .child(sheet),
        )
    }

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
                    if command == "mobile.menu" {
                        workbench.mobile_menu_open = !workbench.mobile_menu_open;
                        cx.notify();
                    } else if panel_item {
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
