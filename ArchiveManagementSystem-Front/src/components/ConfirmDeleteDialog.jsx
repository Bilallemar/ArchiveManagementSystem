import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
} from "@mui/material";
import { useTranslation } from "react-i18next";

export default function ConfirmDeleteDialog({
  open,
  onClose,
  onConfirm,
  title,
  message,
  cancelLabel,
  confirmLabel,
  loading = false,
}) {
  const { t, i18n } = useTranslation("common");

  return (
    <Dialog open={open} onClose={onClose} dir={i18n.dir()}>
      <DialogTitle>{title || t("deleteDialog.title")}</DialogTitle>
      <DialogContent>
        <DialogContentText>
          {message || t("deleteDialog.message")}
        </DialogContentText>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={loading}>
          {cancelLabel || t("deleteDialog.cancel")}
        </Button>
        <Button
          onClick={onConfirm}
          color="error"
          variant="contained"
          disabled={loading}
        >
          {confirmLabel || t("deleteDialog.confirm")}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
