import { Box, Card, Tooltip, Typography } from "@mui/material";

const SERIES_COLORS = ["chart.first", "chart.second", "chart.third"];

const percent = (value, total) =>
  total ? `${((value / total) * 100).toFixed(1)}%` : "0%";

const Dot = ({ color }) => (
  <Box
    component="span"
    sx={{
      width: 10,
      height: 10,
      borderRadius: "50%",
      bgcolor: color,
      flexShrink: 0,
    }}
  />
);

export const ChartCard = ({ title, children, action }) => (
  <Card
    variant="outlined"
    sx={{ p: 2.5, height: "100%", breakInside: "avoid" }}
  >
    <Box
      sx={{
        display: "flex",
        justifyContent: "space-between",
        alignItems: "center",
        gap: 1,
        mb: 2,
      }}
    >
      <Typography variant="h6">{title}</Typography>
      {action}
    </Box>
    {children}
  </Card>
);

// items: [{ label, value, series }]; the first one is the total
export const StatCards = ({ items }) => {
  const total = items[0]?.value || 0;
  return (
    <Box
      sx={{
        display: "grid",
        // many cards: fewer in a row, so the last row is not nearly empty
        gridTemplateColumns: `repeat(auto-fit, minmax(${
          items.length > 6 ? 190 : 150
        }px, 1fr))`,
        "@media print": {
          gridTemplateColumns: `repeat(${items.length > 6 ? 5 : items.length}, 1fr)`,
        },
        gap: 2,
      }}
    >
      {items.map(({ label, value, series }, index) => (
        <Card
          key={label}
          variant="outlined"
          sx={{ p: 2, breakInside: "avoid" }}
        >
          <Box sx={{ display: "flex", alignItems: "center", gap: 1 }}>
            {series !== undefined && <Dot color={SERIES_COLORS[series]} />}
            <Typography variant="body2" color="text.secondary">
              {label}
            </Typography>
          </Box>
          <Box
            sx={{
              display: "flex",
              alignItems: "baseline",
              justifyContent: "space-between",
              flexWrap: "wrap",
              columnGap: 1,
              mt: 0.5,
            }}
          >
            <Typography variant="h4" fontWeight={700}>
              {(value || 0).toLocaleString()}
            </Typography>
            {index > 0 && (
              <Typography variant="body2" color="text.secondary" dir="ltr">
                {percent(value, total)}
              </Typography>
            )}
          </Box>
        </Card>
      ))}
    </Box>
  );
};

// Horizontal bars with the number and share of each item
export const BarList = ({ items, emptyText, series = 0 }) => {
  const max = Math.max(...items.map((item) => item.value || 0), 0);
  const total = items.reduce((sum, item) => sum + (item.value || 0), 0);
  if (max === 0) {
    return <Typography color="text.secondary">{emptyText}</Typography>;
  }
  return (
    <Box sx={{ display: "grid", gap: 1.5 }}>
      {items.map(({ label, value = 0 }) => (
        <Box key={label}>
          <Box
            sx={{
              display: "flex",
              justifyContent: "space-between",
              gap: 1,
              mb: 0.5,
            }}
          >
            <Typography variant="body2">{label}</Typography>
            <Box sx={{ display: "flex", gap: 1, flexShrink: 0 }}>
              <Typography variant="body2" fontWeight={700}>
                {value.toLocaleString()}
              </Typography>
              <Typography
                variant="body2"
                color="text.secondary"
                dir="ltr"
                sx={{ minWidth: 48, textAlign: "end" }}
              >
                {percent(value, total)}
              </Typography>
            </Box>
          </Box>
          <Box sx={{ height: 8, borderRadius: 1, bgcolor: "chart.track" }}>
            <Box
              sx={{
                height: "100%",
                borderRadius: 1,
                bgcolor: SERIES_COLORS[series],
                width: `${(value / max) * 100}%`,
              }}
            />
          </Box>
        </Box>
      ))}
    </Box>
  );
};

// A round number at or above the highest bar, always divisible by 4
const niceMax = (max) => {
  if (max <= 4) return 4;
  const power = 10 ** Math.floor(Math.log10(max));
  const step = [1, 2, 4, 6, 8, 10].find((n) => n * power >= max) * power;
  return Math.ceil(step / 4) * 4;
};

const PLOT_HEIGHT = 200;

/**
 * Columns per month or year.
 * labels: ["Muharram", ...], series: [{ label, values: [3, 0, ...] }]
 */
export const PeriodChart = ({ labels, series, emptyText }) => {
  const max = Math.max(...series.flatMap((s) => s.values), 0);
  if (max === 0) {
    return <Typography color="text.secondary">{emptyText}</Typography>;
  }
  const top = niceMax(max);
  const ticks = [4, 3, 2, 1, 0].map((n) => (top / 4) * n);

  return (
    <Box>
      {series.length > 1 && (
        <Box sx={{ display: "flex", flexWrap: "wrap", gap: 2, mb: 2 }}>
          {series.map((s, i) => (
            <Box
              key={s.label}
              sx={{ display: "flex", alignItems: "center", gap: 0.75 }}
            >
              <Dot color={SERIES_COLORS[i]} />
              <Typography variant="body2">{s.label}</Typography>
            </Box>
          ))}
        </Box>
      )}
      <Box sx={{ display: "flex", gap: 1, pt: 2, overflowX: "auto" }}>
        <Box
          sx={{
            height: PLOT_HEIGHT,
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
            my: "-0.5em",
          }}
        >
          {ticks.map((tick) => (
            <Typography
              key={tick}
              variant="caption"
              color="text.secondary"
              sx={{ lineHeight: "1em", textAlign: "end" }}
            >
              {tick.toLocaleString()}
            </Typography>
          ))}
        </Box>
        <Box
          sx={{
            flex: 1,
            minWidth: labels.length * (series.length > 1 ? 52 : 36),
            position: "relative",
            "@media print": { minWidth: 0 },
          }}
        >
          {ticks.map((tick, i) => (
            <Box
              key={tick}
              sx={{
                position: "absolute",
                insetInline: 0,
                top: (PLOT_HEIGHT / 4) * i,
                borderTop: 1,
                borderColor: "divider",
              }}
            />
          ))}
          <Box sx={{ display: "flex", position: "relative" }}>
            {labels.map((label, i) => (
              <Tooltip
                key={label}
                arrow
                placement="top"
                title={
                  <Box>
                    <strong>{label}</strong>
                    {series.map((s) => (
                      <div key={s.label}>
                        {s.label}: {s.values[i].toLocaleString()}
                      </div>
                    ))}
                  </Box>
                }
              >
                <Box
                  tabIndex={0}
                  sx={{
                    flex: 1,
                    minWidth: 0,
                    "&:hover, &:focus-visible": { bgcolor: "chart.track" },
                  }}
                >
                  <Box
                    sx={{
                      height: PLOT_HEIGHT,
                      display: "flex",
                      alignItems: "flex-end",
                      justifyContent: "center",
                      gap: "2px",
                      px: 0.5,
                    }}
                  >
                    {series.map((s, n) => (
                      <Box
                        key={s.label}
                        sx={{
                          flex: 1,
                          maxWidth: series.length > 1 ? 16 : 28,
                          height: `${(s.values[i] / top) * 100}%`,
                          bgcolor: SERIES_COLORS[n],
                          borderRadius: "4px 4px 0 0",
                          position: "relative",
                        }}
                      >
                        {s.values[i] > 0 && (
                          <Typography
                            component="span"
                            sx={{
                              position: "absolute",
                              bottom: "100%",
                              left: "50%",
                              transform: "translateX(-50%)",
                              fontSize: 11,
                              color: "text.primary",
                            }}
                          >
                            {s.values[i].toLocaleString()}
                          </Typography>
                        )}
                      </Box>
                    ))}
                  </Box>
                  <Typography
                    variant="caption"
                    color="text.secondary"
                    component="div"
                    sx={{ textAlign: "center", mt: 0.75, lineHeight: 1.3 }}
                  >
                    {label}
                  </Typography>
                </Box>
              </Tooltip>
            ))}
          </Box>
        </Box>
      </Box>
    </Box>
  );
};
