import {
  Avatar,
  Box,
  Button,
  Card,
  CardContent,
  CardHeader,
  Chip,
  Container,
  Divider,
  Grid,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import { useTheme } from "@mui/material/styles";
import { jwtDecode } from "jwt-decode";
import moment from "moment";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import toast from "react-hot-toast";
import { useTranslation } from "react-i18next";
import api from "../../services/api";
import { useMyContext } from "../../store/ContextApi";
import {
  getUserManagement,
  translateManagementName,
} from "../../utils/managementUtils";
import TwoFactorCard from "./TwoFactorCard";
import { getUserProfileTexts } from "./userProfileTexts";

const UserProfile = () => {
  const { t } = useTranslation("userProfile");
  const texts = getUserProfileTexts(t);

  const { currentUser, token, isAdmin } = useMyContext();
  const theme = useTheme();

  const [loginSession, setLoginSession] = useState(null);
  const [credentialExpireDate, setCredentialExpireDate] = useState(null);
  const [userManagement, setUserManagement] = useState(null);
  const [loading, setLoading] = useState(false);

  // Change own password
  const [pwForm, setPwForm] = useState({
    currentPassword: "",
    newPassword: "",
    confirmPassword: "",
  });
  const [pwLoading, setPwLoading] = useState(false);

  const {
    register,
    handleSubmit,
    setValue,
    reset,
    formState: { errors },
  } = useForm({
    defaultValues: {
      username: currentUser?.username,
      email: currentUser?.email,
      password: "",
    },
    mode: "onTouched",
  });

  // Load user management info
  useEffect(() => {
    const management = getUserManagement();
    setUserManagement(management);
  }, []);

  // Populate user credentials
  useEffect(() => {
    if (currentUser?.id) {
      setValue("username", currentUser.username);
      setValue("email", currentUser.email);

      const expiredFormatDate = moment(
        currentUser?.credentialsExpiryDate,
      ).format("D MMMM YYYY");
      setCredentialExpireDate(expiredFormatDate);
    }
  }, [currentUser, setValue]);

  // Decode token for last login
  useEffect(() => {
    if (token) {
      const decodedToken = jwtDecode(token);
      const lastLoginSession = moment
        .unix(decodedToken.iat)
        .format("dddd, D MMMM YYYY, h:mm A");
      setLoginSession(lastLoginSession);
    }
  }, [token]);

  const handleUpdateCredential = async (data) => {
    try {
      setLoading(true);
      const formData = new URLSearchParams();
      formData.append("token", token);
      formData.append("newUsername", data.username);
      formData.append("newPassword", data.password);

      await api.post("/auth/update-credentials", formData, {
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
      });
      toast.success(texts.updateSuccess);

      // clear the password field after a successful update
      reset({
        username: data.username,
        email: currentUser?.email,
        password: "",
      });
    } catch (error) {
      toast.error(texts.updateFailed);
    } finally {
      setLoading(false);
    }
  };

  // ---- Change own password ----
  const handleChangePassword = async (e) => {
    e.preventDefault();
    const { currentPassword, newPassword, confirmPassword } = pwForm;

    if (!currentPassword || !newPassword || !confirmPassword) {
      toast.error(texts.fillAllFields);
      return;
    }
    if (newPassword.length < 8) {
      toast.error(texts.passwordMinLength);
      return;
    }
    if (newPassword !== confirmPassword) {
      toast.error(texts.passwordMismatch);
      return;
    }

    try {
      setPwLoading(true);
      const formData = new URLSearchParams();
      formData.append("currentPassword", currentPassword);
      formData.append("newPassword", newPassword);

      await api.post("/auth/change-password", formData, {
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
      });

      toast.success(texts.passwordChanged);
      setPwForm({ currentPassword: "", newPassword: "", confirmPassword: "" });
    } catch (error) {
      const message = error?.response?.data;
      toast.error(
        typeof message === "string" && message.includes("Current password")
          ? texts.currentPasswordWrong
          : texts.updateFailed,
      );
    } finally {
      setPwLoading(false);
    }
  };

  const expireInfo = texts.credentialExpireInfo?.replace(
    "{date}",
    credentialExpireDate,
  );

  return (
    <Box
      sx={{
        minHeight: "calc(100vh - 74px)",
        py: 4,
        bgcolor: theme.palette.background.default,
        "& .MuiTypography-root": { fontFamily: "B nazanin" },
      }}
    >
      <Container maxWidth="lg">
        <Grid container spacing={3}>
          {/* ================= Left column ================= */}
          <Grid item xs={12} md={6}>
            <Stack spacing={3}>
              {/* Profile summary */}
              <Card>
                <CardContent>
                  <Stack alignItems="center" spacing={1.5} sx={{ py: 1 }}>
                    <Avatar
                      alt={currentUser?.username}
                      src="/static/images/avatar/1.jpg"
                      sx={{ width: 88, height: 88 }}
                    />
                    <Typography variant="h5" fontWeight={600}>
                      {currentUser?.username}
                    </Typography>
                    <Typography variant="body2" color="text.secondary">
                      {currentUser?.email}
                    </Typography>

                    {isAdmin ? (
                      <Chip label={texts.accountSetting} color="error" />
                    ) : userManagement ? (
                      <Chip
                        label={translateManagementName(userManagement.managementName)}
                        color="primary"
                      />
                    ) : (
                      <Chip label={texts.accountLocked} color="warning" />
                    )}
                  </Stack>

                  {userManagement && !isAdmin && (
                    <>
                      <Divider sx={{ my: 2 }} />
                      <Typography variant="body2">
                        {texts.department}: {translateManagementName(userManagement.managementName)}
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        {expireInfo}
                      </Typography>
                    </>
                  )}
                </CardContent>
              </Card>

              {/* Update credentials */}
              {/* <Card>
                <CardHeader
                  title={texts.updateUserCredentials}
                  titleTypographyProps={{ variant: "h6", fontWeight: 600 }}
                />
                <Divider />
                <CardContent>
                  <form onSubmit={handleSubmit(handleUpdateCredential)}>
                    <Stack spacing={2.5}>
                      <TextField
                        fullWidth
                        id="username"
                        label={texts.usernameLabel}
                        placeholder={texts.usernamePlaceholder}
                        InputLabelProps={{ shrink: true }}
                        error={Boolean(errors.username)}
                        helperText={errors.username?.message}
                        {...register("username", {
                          required: texts.requiredField || "Required",
                        })}
                      />

                      <TextField
                        fullWidth
                        id="email"
                        type="email"
                        label={texts.emailLabel}
                        placeholder={texts.emailPlaceholder}
                        InputLabelProps={{ shrink: true }}
                        InputProps={{ readOnly: true }}
                        {...register("email")}
                      />

                      <TextField
                        fullWidth
                        id="password"
                        type="password"
                        autoComplete="new-password"
                        label={texts.passwordLabel}
                        placeholder={texts.passwordPlaceholder}
                        InputLabelProps={{ shrink: true }}
                        error={Boolean(errors.password)}
                        helperText={errors.password?.message}
                        {...register("password", {
                          minLength: {
                            value: 6,
                            message:
                              texts.passwordMin || "Minimum 6 characters",
                          },
                        })}
                      />

                      <Button
                        type="submit"
                        variant="contained"
                        fullWidth
                        disabled={loading}
                      >
                        {loading ? texts.pleaseWait : texts.updateButton}
                      </Button>
                    </Stack>
                  </form>
                </CardContent>
              </Card> */}

              {/* Change password */}
              <Card>
                <CardHeader
                  title={texts.changePassword}
                  titleTypographyProps={{ variant: "h6", fontWeight: 600 }}
                />
                <Divider />
                <CardContent>
                  <form onSubmit={handleChangePassword}>
                    <Stack spacing={2.5}>
                      <TextField
                        fullWidth
                        type="password"
                        label={texts.currentPassword}
                        autoComplete="current-password"
                        InputLabelProps={{ shrink: true }}
                        value={pwForm.currentPassword}
                        onChange={(e) =>
                          setPwForm({
                            ...pwForm,
                            currentPassword: e.target.value,
                          })
                        }
                      />
                      <TextField
                        fullWidth
                        type="password"
                        label={texts.newPassword}
                        autoComplete="new-password"
                        InputLabelProps={{ shrink: true }}
                        value={pwForm.newPassword}
                        onChange={(e) =>
                          setPwForm({ ...pwForm, newPassword: e.target.value })
                        }
                      />
                      <TextField
                        fullWidth
                        type="password"
                        label={texts.confirmNewPassword}
                        autoComplete="new-password"
                        InputLabelProps={{ shrink: true }}
                        value={pwForm.confirmPassword}
                        onChange={(e) =>
                          setPwForm({
                            ...pwForm,
                            confirmPassword: e.target.value,
                          })
                        }
                      />
                      <Button
                        type="submit"
                        variant="contained"
                        fullWidth
                        disabled={pwLoading}
                      >
                        {pwLoading ? texts.pleaseWait : texts.changePassword}
                      </Button>
                    </Stack>
                  </form>
                </CardContent>
              </Card>
            </Stack>
          </Grid>

          {/* ================= Right column ================= */}
          <Grid item xs={12} md={6}>
            <Stack spacing={3}>
              <TwoFactorCard />

              {/* Last login */}
              <Card>
                <CardHeader
                  title={texts.lastLoginSession}
                  titleTypographyProps={{ variant: "h6", fontWeight: 600 }}
                />
                <Divider />
                <CardContent>
                  <Typography variant="body2" color="text.secondary">
                    {loginSession}
                  </Typography>
                </CardContent>
              </Card>
            </Stack>
          </Grid>
        </Grid>
      </Container>
    </Box>
  );
};

export default UserProfile;
