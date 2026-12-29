import DarkModeIcon from "@mui/icons-material/DarkModeOutlined";
import LightModeIcon from "@mui/icons-material/LightModeOutlined";
import { IconButton, Tooltip } from "@mui/material";
import { useTranslation } from "react-i18next";
import getSystemTexts from "../helpers/getSystemTexts";
import { useMyContext } from "../store/ContextApi";

// Switches between the light and dark mode. The choice is kept in the browser.
const ThemeToggle = ({ sx }) => {
  const { mode, toggleTheme } = useMyContext();
  const { t } = useTranslation("system");
  const { theme } = getSystemTexts(t);
  const isDark = mode === "dark";
  const label = isDark ? theme.light : theme.dark;

  return (
    <Tooltip title={label}>
      <IconButton
        onClick={toggleTheme}
        aria-label={label}
        sx={{ color: "text.secondary", ...sx }}
      >
        {isDark ? <LightModeIcon /> : <DarkModeIcon />}
      </IconButton>
    </Tooltip>
  );
};

export default ThemeToggle;
