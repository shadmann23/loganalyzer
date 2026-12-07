package logguard;

import javafx.scene.Scene;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Holds the dark dashboard stylesheet and applies it to a scene. */
public class Theme {
    private static final String CSS = """
            .root {
                -fx-font-family: "Segoe UI", Arial, sans-serif;
                -fx-font-size: 13px;
                -fx-base: #1e293b;
                -fx-background: #0f172a;
                -fx-background-color: #0f172a;
                -fx-control-inner-background: #1e293b;
                -fx-control-inner-background-alt: #172033;
                -fx-accent: #0ea5e9;
                -fx-focus-color: #38bdf8;
                -fx-faint-focus-color: transparent;
                -fx-selection-bar: #0369a1;
                -fx-selection-bar-non-focused: #075985;
            }
            .label { -fx-text-fill: #e2e8f0; }

            .header {
                -fx-background-color: linear-gradient(to right, #0b1220, #12304f);
                -fx-padding: 16 24 16 24;
            }
            .app-title { -fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white; }
            .app-subtitle { -fx-font-size: 12px; -fx-text-fill: #7dd3fc; }

            .card {
                -fx-background-color: #1e293b;
                -fx-background-radius: 10;
                -fx-border-color: #334155;
                -fx-border-radius: 10;
                -fx-padding: 12 16 12 16;
            }
            .card-title { -fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #94a3b8; }
            .card-value { -fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: white; }
            .value-critical { -fx-text-fill: #ef4444; }
            .value-high { -fx-text-fill: #f97316; }
            .value-medium { -fx-text-fill: #eab308; }

            .field-label { -fx-text-fill: #94a3b8; }
            .hint { -fx-font-size: 12px; -fx-text-fill: #94a3b8; }
            .status-bar { -fx-background-color: #0b1220; -fx-padding: 8 24 8 24; }
            .status-label { -fx-text-fill: #94a3b8; }

            .primary-button {
                -fx-background-color: #0ea5e9;
                -fx-text-fill: white;
                -fx-font-weight: bold;
                -fx-background-radius: 6;
                -fx-padding: 7 18 7 18;
                -fx-cursor: hand;
            }
            .primary-button:hover { -fx-background-color: #38bdf8; }
            .primary-button:disabled { -fx-opacity: 0.5; }
            .ghost-button {
                -fx-background-color: #334155;
                -fx-text-fill: #e2e8f0;
                -fx-background-radius: 6;
                -fx-padding: 7 14 7 14;
                -fx-cursor: hand;
            }
            .ghost-button:hover { -fx-background-color: #475569; }

            .badge {
                -fx-background-radius: 10;
                -fx-padding: 2 10 2 10;
                -fx-font-size: 11px;
                -fx-font-weight: bold;
                -fx-text-fill: #0f172a;
            }
            .badge-critical { -fx-background-color: #ef4444; -fx-text-fill: white; }
            .badge-high { -fx-background-color: #f97316; }
            .badge-medium { -fx-background-color: #eab308; }
            .badge-low { -fx-background-color: #22c55e; }

            .table-view { -fx-background-color: transparent; -fx-border-color: #334155; -fx-border-radius: 6; }
            .table-view .column-header-background { -fx-background-color: #0f172a; }
            .table-view .column-header, .table-view .filler {
                -fx-background-color: #0f172a;
                -fx-border-color: #334155;
                -fx-border-width: 0 0 1 0;
            }
            .table-view .column-header .label { -fx-text-fill: #94a3b8; -fx-font-weight: bold; }
            .table-row-cell { -fx-cell-size: 34px; }
            .table-cell { -fx-alignment: CENTER_LEFT; }

            .detail-box { -fx-font-family: "Consolas", "Courier New", monospace; -fx-font-size: 12px; }
            .detail-box .content { -fx-background-color: #0b1220; }

            .split-pane { -fx-background-color: transparent; -fx-padding: 0; }
            .split-pane > .split-pane-divider { -fx-background-color: transparent; -fx-padding: 0 4 0 4; }

            .tab-pane > .tab-header-area > .tab-header-background { -fx-background-color: transparent; }
            .tab-pane > .tab-content-area {
                -fx-background-color: #1e293b;
                -fx-background-radius: 10;
                -fx-padding: 8;
            }

            .chart-title { -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #e2e8f0; }
            .chart-plot-background { -fx-background-color: transparent; }
            .axis { -fx-tick-label-fill: #94a3b8; }
            .axis-label { -fx-text-fill: #94a3b8; }
            .chart-vertical-grid-lines, .chart-horizontal-grid-lines { -fx-stroke: #273449; }
            .chart-pie-label { -fx-fill: #e2e8f0; }
            .chart-pie-label-line { -fx-stroke: #64748b; }
            .default-color0.chart-bar { -fx-bar-fill: #38bdf8; }
            .default-color0.chart-series-line { -fx-stroke: #ef4444; }
            .default-color1.chart-series-line { -fx-stroke: #22c55e; }
            .default-color0.chart-legend-item-symbol { -fx-background-color: #ef4444; }
            .default-color1.chart-legend-item-symbol { -fx-background-color: #22c55e; }
            """;

    public static void apply(Scene scene) {
        try {
            Path file = Files.createTempFile("logguard-theme", ".css");
            Files.writeString(file, CSS, StandardCharsets.UTF_8);
            file.toFile().deleteOnExit();
            scene.getStylesheets().add(file.toUri().toString());
        } catch (IOException e) {
            System.err.println("Could not load theme: " + e.getMessage());
        }
    }
}