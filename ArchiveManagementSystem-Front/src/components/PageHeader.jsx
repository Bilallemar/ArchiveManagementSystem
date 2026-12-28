import ArrowBackIcon from "@mui/icons-material/ArrowBack";
import ArrowForwardIcon from "@mui/icons-material/ArrowForward";
import { Box, Button, Typography } from "@mui/material";
import { useTranslation } from "react-i18next";

export default function PageHeader({ title, backLabel, onBack }) {
  const { i18n } = useTranslation();
  const isRtl = i18n.dir() === "rtl";

  return (
    <Box
      dir={i18n.dir()}
      sx={{ display: "flex", alignItems: "center", gap: 2, mb: 3 }}
    >
      <Button
        startIcon={isRtl ? <ArrowForwardIcon /> : <ArrowBackIcon />}
        onClick={onBack}
        sx={{ "& .MuiButton-startIcon": { mx: 0.5 } }}
      >
        {backLabel}
      </Button>
      <Typography variant="h4" fontWeight="bold">
        {title}
      </Typography>
    </Box>
  );
}
