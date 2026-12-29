import i18n from "../i18n";

export const apiText = (key, options) => i18n.t(`apiErrors:${key}`, options);

// The backend sends a code such as "PASSWORD_TOO_SHORT" or
// "SCANNER_FILE_NOT_FOUND:scan1.pdf". Any other message is shown unchanged.
export const translateApiMessage = (message) => {
  const match = /^([A-Z][A-Z0-9_]+)(?::(.*))?$/.exec(message || "");
  if (!match || !i18n.exists(`apiErrors:${match[1]}`)) return message;
  return apiText(match[1], { name: match[2] });
};

// Message of a failed request: the server's own text when it sent one
export const requestErrorText = (error, fallback) =>
  error?.response?.data?.message ||
  (error?.request && !error?.response
    ? i18n.t("system:network.noResponse")
    : fallback);
