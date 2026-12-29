import { CalendarToday, ChevronLeft, ChevronRight } from "@mui/icons-material";
import {
  Box,
  Button,
  Grid,
  IconButton,
  Popover,
  TextField,
  Typography,
} from "@mui/material";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import {
  daysInHijriMonth,
  toGregorian,
  toHijri,
} from "../utils/hijriCalendar";
import getSystemTexts from "../helpers/getSystemTexts";

function parseHijri(value) {
  if (!value) return null;
  const [y, m, d] = value.split("/").map(Number);
  if (!y || !m || !d) return null;
  return { year: y, month: m, day: d };
}

const HijriDatePicker = ({
  label,
  value,
  onChange,
  error,
  helperText,
  required = false,
  disabled = false,
  fullWidth = true,
}) => {
  const { t, i18n } = useTranslation("system");
  const { calendar } = getSystemTexts(t);
  const isRtl = i18n.dir() === "rtl";

  const [anchorEl, setAnchorEl] = useState(null);
  const parsedValue = parseHijri(value);
  const todayHijri = toHijri(new Date());
  const [displayYear, setDisplayYear] = useState(
    parsedValue ? parsedValue.year : todayHijri.year,
  );
  const [displayMonth, setDisplayMonth] = useState(
    parsedValue ? parsedValue.month : todayHijri.month,
  );

  const handleClick = (event) => {
    if (!disabled) {
      const current = parseHijri(value) || toHijri(new Date());
      setDisplayYear(current.year);
      setDisplayMonth(current.month);
      setAnchorEl(event.currentTarget);
    }
  };

  const handleClose = () => setAnchorEl(null);

  const handleDateSelect = (day) => {
    onChange(`${displayYear}/${displayMonth}/${day}`);
    handleClose();
  };

  const handleMonthChange = (direction) => {
    let m = displayMonth + direction;
    let y = displayYear;
    if (m > 12) {
      m = 1;
      y += 1;
    }
    if (m < 1) {
      m = 12;
      y -= 1;
    }
    setDisplayMonth(m);
    setDisplayYear(y);
  };

  const getDaysInMonth = () => {
    const total = daysInHijriMonth(displayYear, displayMonth);
    // The week starts on Saturday, but getDay() counts from Sunday
    const firstWeekday =
      (toGregorian(displayYear, displayMonth, 1).getDay() + 1) % 7;
    const days = [];
    for (let i = 0; i < firstWeekday; i++) days.push(null);
    for (let i = 1; i <= total; i++) days.push(i);
    return days;
  };

  const open = Boolean(anchorEl);

  return (
    <>
      <TextField
        fullWidth={fullWidth}
        label={label}
        value={value || ""}
        onClick={handleClick}
        error={error}
        helperText={helperText}
        required={required}
        disabled={disabled}
        InputLabelProps={{ shrink: true }}
        InputProps={{
          readOnly: true,
          endAdornment: (
            <IconButton onClick={handleClick} edge="end" disabled={disabled}>
              <CalendarToday />
            </IconButton>
          ),
          sx: { direction: isRtl ? "rtl" : "ltr" },
        }}
        placeholder="YYYY/M/D"
        sx={{
          "& .MuiInputBase-input": {
            textAlign: isRtl ? "right" : "left",
            direction: isRtl ? "rtl" : "ltr",
            cursor: "pointer",
          },
        }}
      />

      <Popover
        open={open}
        anchorEl={anchorEl}
        onClose={handleClose}
        anchorOrigin={{
          vertical: "bottom",
          horizontal: isRtl ? "right" : "left",
        }}
        transformOrigin={{
          vertical: "top",
          horizontal: isRtl ? "right" : "left",
        }}
      >
        <Box sx={{ p: 2, width: 320, direction: isRtl ? "rtl" : "ltr" }}>
          <Box
            sx={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              mb: 2,
            }}
          >
            <IconButton onClick={() => handleMonthChange(-1)} size="small">
              <ChevronLeft />
            </IconButton>
            <Typography variant="h6" sx={{ fontFamily: "Vazirmatn" }}>
              {calendar.months[displayMonth - 1]} {displayYear}
            </Typography>
            <IconButton onClick={() => handleMonthChange(1)} size="small">
              <ChevronRight />
            </IconButton>
          </Box>

          <Grid container spacing={1} sx={{ mb: 1 }}>
            {calendar.weekDays.map((day, index) => (
              <Grid item xs={12 / 7} key={index}>
                <Box
                  sx={{
                    textAlign: "center",
                    fontWeight: "bold",
                    fontSize: "0.875rem",
                    color: "primary.main",
                  }}
                >
                  {day}
                </Box>
              </Grid>
            ))}
          </Grid>

          <Grid container spacing={1}>
            {getDaysInMonth().map((day, index) => {
              const isSelected =
                parsedValue &&
                parsedValue.day === day &&
                parsedValue.month === displayMonth &&
                parsedValue.year === displayYear;
              return (
                <Grid item xs={12 / 7} key={index}>
                  {day ? (
                    <Button
                      onClick={() => handleDateSelect(day)}
                      sx={{
                        minWidth: "auto",
                        width: "100%",
                        aspectRatio: "1",
                        p: 0,
                        fontSize: "0.875rem",
                        bgcolor: isSelected ? "primary.main" : "transparent",
                        color: isSelected ? "white" : "text.primary",
                        "&:hover": { bgcolor: "primary.light", color: "white" },
                      }}
                    >
                      {day}
                    </Button>
                  ) : (
                    <Box sx={{ width: "100%", aspectRatio: "1" }} />
                  )}
                </Grid>
              );
            })}
          </Grid>

          <Box sx={{ mt: 2, display: "flex", justifyContent: "center" }}>
            <Button
              onClick={() => {
                const today = toHijri(new Date());
                onChange(`${today.year}/${today.month}/${today.day}`);
                setDisplayYear(today.year);
                setDisplayMonth(today.month);
                handleClose();
              }}
              variant="outlined"
              size="small"
            >
              {calendar.today}
            </Button>
          </Box>
        </Box>
      </Popover>
    </>
  );
};

export default HijriDatePicker;
