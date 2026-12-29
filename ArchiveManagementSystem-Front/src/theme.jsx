import { createTheme } from "@mui/material/styles";
import i18n from "./i18n";

export const createAppTheme = (mode = "light", direction = "rtl") => {
  console.log("Creating theme with direction:", direction);

  return createTheme({
    direction: direction,
    palette: {
      mode,
      primary: {
        main: mode === "dark" ? "#90caf9" : "#1976d2",
      },
      secondary: {
        main: mode === "dark" ? "#f48fb1" : "#dc004e",
      },
      background: {
        default: mode === "dark" ? "#121212" : "#fafafa",
        paper: mode === "dark" ? "#1e1e1e" : "#ffffff",
      },
      text: {
        primary: mode === "dark" ? "#ffffff" : "#000000",
        secondary: mode === "dark" ? "#b0b0b0" : "#666666",
      },
      // Use these names in sx instead of fixed colors, e.g.
      // bgcolor: "surface.header", so that both modes stay readable
      surface: {
        header: mode === "dark" ? "#2a2d31" : "#f5f7fa",
        soft: mode === "dark" ? "#262626" : "#fafafa",
        buttonHover: mode === "dark" ? "#64b5f6" : "#1d252e",
        badge: mode === "dark" ? "rgba(59,130,246,0.18)" : "#EFF6FF",
      },
      // Chart series, in this order: checked for color blindness in both modes
      chart: {
        first: mode === "dark" ? "#338ced" : "#257de0",
        second: mode === "dark" ? "#e76624" : "#f47230",
        third: mode === "dark" ? "#00a888" : "#00b894",
        track: mode === "dark" ? "rgba(255,255,255,0.08)" : "rgba(0,0,0,0.05)",
      },
      sidebar: {
        text: mode === "dark" ? "#e6e9ee" : "#1a2236",
        muted: mode === "dark" ? "#9aa5b1" : "#8a96a3",
        divider: mode === "dark" ? "rgba(255,255,255,0.12)" : "rgba(0,0,0,0.08)",
        hover: mode === "dark" ? "rgba(255,255,255,0.06)" : "rgba(0,0,0,0.04)",
        activeBg: mode === "dark" ? "rgba(74,144,217,0.24)" : "rgba(74,144,217,0.12)",
        activeDot: "#4A90D9",
      },
    },
    typography: {
      fontFamily:
        direction === "rtl"
          ? '"Vazirmatn", "Tahoma", "Arial", sans-serif'
          : '"Roboto", "Helvetica", "Arial", sans-serif',
      h1: { fontSize: "2.5rem", fontWeight: 700 },
      h2: { fontSize: "2rem", fontWeight: 600 },
      h3: { fontSize: "1.75rem", fontWeight: 600 },
      h4: { fontSize: "1.5rem", fontWeight: 600 },
      h5: { fontSize: "1.25rem", fontWeight: 600 },
      h6: { fontSize: "1rem", fontWeight: 600 },
      body1: { fontSize: "1rem", fontWeight: 400 },
      body2: { fontSize: "0.875rem", fontWeight: 400 },
    },
    components: {
      // Logical margins keep the space between icon and text in RTL too
      MuiTab: {
        styleOverrides: {
          root: {
            "& > .MuiTab-iconWrapper": { margin: 0, marginInlineEnd: 8 },
          },
        },
      },
      MuiAlert: {
        styleOverrides: {
          icon: { marginRight: 0, marginInlineEnd: 12 },
        },
      },
      MuiTablePagination: {
        defaultProps: {
          getItemAriaLabel: (type) => i18n.t(`system:pagination.${type}`),
        },
      },
      MuiCssBaseline: {
        styleOverrides: {
          body: {
            direction: direction,
          },
        },
      },
      MuiDrawer: {
        styleOverrides: {
          paper: {
            direction: direction,
          },
        },
      },
      MuiAppBar: {
        styleOverrides: {
          root: {
            direction: direction,
          },
        },
      },
      MuiButton: {
        styleOverrides: {
          root: {
            textTransform: "none",
            borderRadius: 8,
          },
        },
      },
      MuiCard: {
        styleOverrides: {
          root: {
            borderRadius: 12,
          },
        },
      },
    },
  });
};
