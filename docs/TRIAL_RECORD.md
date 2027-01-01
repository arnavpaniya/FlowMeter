# FlowMeter experimental record

[Project team and guides](../README.md#project-team) · [Test procedure](../DEMO.md)

**BMS Institute of Technology and Management (BMSIT)**

**Student team** — Arnav Paniya, Chinmay Ravindra Gowda and Niharika M

**Under the guidance of**

- **Dr. Vijayalakshmi G V** — Professor, [Electronics and Communication Engineering, BMSIT](https://bmsit.ac.in/dep-ece.php)
- **[Dr. Alex Noel Joseph Raj](https://www.linkedin.com/in/alex-noel-joseph-raj-25b35b13/)** — Senior Engineer, Cyber AI Hub, Momentum One Zero (formerly ECIT), Queen’s University Belfast, Northern Ireland, United Kingdom

## Conditions

Copy this sheet for each test session. Record the date, operator, sensor model, firmware version, calibration factor, reservoir starting level and collection vessel resolution. Mark the valve positions so they can be reproduced.

Use a stopwatch for the actual discharge time. The app timer includes the waiting periods before and after flow. Save the test CSV and serial log under the same trial identifier.

| Trial | Valve opening | Outlet mL | Discharge s | Serial pulses | App pulses | App mL | Error % | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| A1 | Low | | | | | | | |
| A2 | Low | | | | | | | |
| A3 | Low | | | | | | | |
| B1 | Medium | | | | | | | |
| B2 | Medium | | | | | | | |
| B3 | Medium | | | | | | | |
| C1 | Full | | | | | | | |
| C2 | Full | | | | | | | |
| C3 | Full | | | | | | | |

## Interpretation

- Use the collected outlet volume as the reference. The app compares against a fixed 1,000 mL. If the collected volume differs, calculate the error separately using the [measurement formula](../README.md#measurement-method).
- Record a missing signal, device restart or spill in **Notes**. Keep failed trials visible and exclude them from calibration. Repeat each failed trial with a new identifier.
- Compare the serial and app counts before adjusting the calibration factor. With consistent counts, estimate pulses per litre as total pulses divided by total collected litres across valid calibration runs.
- Use fresh pours to validate the new factor. Report the number of valid trials, mean absolute percentage error and range of results for each valve position.
