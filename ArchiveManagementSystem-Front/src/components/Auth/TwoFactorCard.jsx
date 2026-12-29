import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  CardHeader,
  Chip,
  Divider,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import { QRCodeSVG } from "qrcode.react";
import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { useTranslation } from "react-i18next";
import api from "../../services/api";
import { getUserProfileTexts } from "./userProfileTexts";

const formHeaders = {
  headers: { "Content-Type": "application/x-www-form-urlencoded" },
};

// Error messages are shown by services/api.jsx
const TwoFactorCard = () => {
  const { t } = useTranslation("userProfile");
  const texts = getUserProfileTexts(t);
  const [enabled, setEnabled] = useState(null); // null = still loading
  const [setup, setSetup] = useState(null); // { secret, otpAuthUrl }
  const [code, setCode] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    api
      .get("/auth/user/2fa-status")
      .then(({ data }) => setEnabled(data.is2faEnabled))
      .catch(() => {});
  }, []);

  const run = async (action) => {
    setSaving(true);
    try {
      await action();
    } catch {
      setCode("");
    } finally {
      setSaving(false);
    }
  };

  const startSetup = () =>
    run(async () => {
      const { data } = await api.post("/auth/enable-2fa");
      setSetup(data);
      setCode("");
    });

  const submitCode = (e) => {
    e.preventDefault();
    run(async () => {
      const url = enabled ? "/auth/disable-2fa" : "/auth/verify-2fa";
      await api.post(url, new URLSearchParams({ code }), formHeaders);
      toast.success(enabled ? texts.mfaTurnedOff : texts.twoFAVerifySuccess);
      setEnabled(!enabled);
      setSetup(null);
      setCode("");
    });
  };

  return (
    <Card>
      <CardHeader
        title={texts.mfaTitle}
        titleTypographyProps={{ variant: "h6", fontWeight: 600 }}
        action={
          enabled !== null && (
            <Chip
              size="small"
              color={enabled ? "success" : "default"}
              label={enabled ? texts.mfaEnabled : texts.mfaDisabled}
            />
          )
        }
      />
      <Divider />
      <CardContent>
        <Stack spacing={2.5}>
          <Typography variant="body2" color="text.secondary">
            {texts.mfaDescription}
          </Typography>

          {enabled === false && !setup && (
            <Button variant="contained" onClick={startSetup} disabled={saving}>
              {texts.enableMFA}
            </Button>
          )}

          {setup && (
            <>
              <Typography variant="body2">{texts.mfaScan}</Typography>
              <Box
                sx={{ alignSelf: "center", bgcolor: "#fff", p: 2, lineHeight: 0 }}
              >
                <QRCodeSVG value={setup.otpAuthUrl} size={190} />
              </Box>
              <Typography variant="body2">{texts.mfaManual}</Typography>
              <Typography
                dir="ltr"
                sx={{ textAlign: "center", wordBreak: "break-all" }}
                style={{ fontFamily: "monospace" }}
              >
                {setup.secret}
              </Typography>
              <Alert severity="warning">{texts.mfaKeepPhone}</Alert>
            </>
          )}

          {(setup || enabled) && (
            <form onSubmit={submitCode}>
              <Stack spacing={2}>
                {enabled && (
                  <Typography variant="body2">{texts.mfaDisableHelp}</Typography>
                )}
                <TextField
                  fullWidth
                  label={texts.enter2FACode}
                  value={code}
                  onChange={(e) =>
                    setCode(e.target.value.replace(/[^0-9]/g, "").slice(0, 6))
                  }
                  autoComplete="one-time-code"
                  InputLabelProps={{ shrink: true }}
                  inputProps={{ inputMode: "numeric", dir: "ltr" }}
                />
                <Button
                  type="submit"
                  variant="contained"
                  color={enabled ? "error" : "primary"}
                  disabled={saving || code.length !== 6}
                >
                  {enabled ? texts.disableMFA : texts.verify2FA}
                </Button>
              </Stack>
            </form>
          )}
        </Stack>
      </CardContent>
    </Card>
  );
};

export default TwoFactorCard;
