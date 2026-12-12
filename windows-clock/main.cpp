#ifndef UNICODE
#define UNICODE
#endif
#ifndef _UNICODE
#define _UNICODE
#endif
#define WIN32_LEAN_AND_MEAN

#include <windows.h>
#include <cmath>
#include <cwchar>

namespace {

enum ClockStyle {
    STYLE_FLIP = 1,
    STYLE_MINIMAL = 2,
    STYLE_ANALOG = 3
};

struct ThemePalette {
    COLORREF bg;
    COLORREF cardTop;
    COLORREF cardBottom;
    COLORREF cardBorder;
    COLORREF digit;
    COLORREF accent;
    COLORREF muted;
};

const ThemePalette THEMES[] = {
    // 0: Obsidian White
    { RGB(7, 9, 13), RGB(28, 35, 50), RGB(20, 26, 38), RGB(42, 52, 72), RGB(243, 246, 251), RGB(56, 189, 248), RGB(140, 152, 173) },
    // 1: Cyber Cyan
    { RGB(5, 10, 20), RGB(15, 32, 56), RGB(10, 23, 42), RGB(30, 58, 95), RGB(224, 242, 254), RGB(56, 189, 248), RGB(125, 211, 252) },
    // 2: Warm Amber
    { RGB(13, 9, 5), RGB(36, 23, 10), RGB(26, 16, 7), RGB(69, 43, 17), RGB(254, 243, 199), RGB(251, 191, 36), RGB(217, 170, 90) },
    // 3: Emerald Mint
    { RGB(4, 13, 10), RGB(11, 37, 27), RGB(8, 28, 20), RGB(19, 65, 48), RGB(209, 250, 229), RGB(52, 211, 153), RGB(110, 231, 183) },
    // 4: Crimson Night
    { RGB(14, 5, 8), RGB(38, 13, 21), RGB(26, 9, 14), RGB(72, 24, 38), RGB(254, 226, 226), RGB(248, 113, 113), RGB(220, 140, 145) }
};

const int THEME_COUNT = sizeof(THEMES) / sizeof(THEMES[0]);

const wchar_t* UZ_WEEKDAYS[] = {
    L"Якшанба",
    L"Душанба",
    L"Сешанба",
    L"Чоршанба",
    L"Пайшанба",
    L"Жума",
    L"Шанба"
};

const wchar_t* UZ_MONTHS[] = {
    L"Январь",
    L"Февраль",
    L"Март",
    L"Апрель",
    L"Май",
    L"Июнь",
    L"Июль",
    L"Август",
    L"Сентябрь",
    L"Октябрь",
    L"Ноябрь",
    L"Декабрь"
};

int g_style = STYLE_FLIP;
int g_themeIdx = 0;
bool g_is24Hour = true;
bool g_showHint = true;
bool g_isFullscreen = true;
bool g_screensaverMode = false;
POINT g_initialCursor = { -1, -1 };
DWORD g_startTick = 0;
RECT g_windowedRect = { 120, 90, 1120, 690 };

const int PIXEL_SHIFT_X[] = { 0, 6, 10, 4, -6, -10, -4 };
const int PIXEL_SHIFT_Y[] = { 0, -4, 4, 8, 6, -2, -8 };

HFONT MakeFont(int heightPx, int weight, const wchar_t* face) {
    return CreateFontW(
        heightPx, 0, 0, 0, weight, FALSE, FALSE, FALSE,
        DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS,
        CLEARTYPE_QUALITY, DEFAULT_PITCH | FF_DONTCARE, face
    );
}

void ToggleFullscreen(HWND hwnd) {
    g_isFullscreen = !g_isFullscreen;
    if (g_isFullscreen) {
        GetWindowRect(hwnd, &g_windowedRect);
        SetWindowLongPtrW(hwnd, GWL_STYLE, static_cast<LONG_PTR>(WS_POPUP | WS_VISIBLE));
        MONITORINFO mi = { sizeof(mi) };
        GetMonitorInfoW(MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST), &mi);
        SetWindowPos(
            hwnd, HWND_TOP,
            mi.rcMonitor.left, mi.rcMonitor.top,
            mi.rcMonitor.right - mi.rcMonitor.left,
            mi.rcMonitor.bottom - mi.rcMonitor.top,
            SWP_FRAMECHANGED | SWP_SHOWWINDOW
        );
    } else {
        SetWindowLongPtrW(hwnd, GWL_STYLE, static_cast<LONG_PTR>(WS_OVERLAPPEDWINDOW | WS_VISIBLE));
        SetWindowPos(
            hwnd, HWND_TOP,
            g_windowedRect.left, g_windowedRect.top,
            g_windowedRect.right - g_windowedRect.left,
            g_windowedRect.bottom - g_windowedRect.top,
            SWP_FRAMECHANGED | SWP_SHOWWINDOW
        );
    }
}

void DrawFlipCard(
    HDC dc,
    const RECT& r,
    const wchar_t* text,
    const wchar_t* badge,
    const ThemePalette& p,
    COLORREF textColor
) {
    int w = r.right - r.left;
    int h = r.bottom - r.top;
    int corner = (h / 10 > 12) ? (h / 10) : 12;

    HPEN borderPen = CreatePen(PS_SOLID, 2, p.cardBorder);
    HBRUSH cardBrush = CreateSolidBrush(p.cardBottom);
    HGDIOBJ oldPen = SelectObject(dc, borderPen);
    HGDIOBJ oldBrush = SelectObject(dc, cardBrush);
    RoundRect(dc, r.left, r.top, r.right, r.bottom, corner * 2, corner * 2);

    // Top half slightly lighter
    RECT topHalf = { r.left + 2, r.top + 2, r.right - 2, r.top + h / 2 };
    HBRUSH topBrush = CreateSolidBrush(p.cardTop);
    FillRect(dc, &topHalf, topBrush);
    DeleteObject(topBrush);

    // Digits
    int fontPx = static_cast<int>(h * 0.66);
    HFONT digitFont = MakeFont(fontPx, FW_BOLD, L"Consolas");
    HGDIOBJ oldFont = SelectObject(dc, digitFont);
    SetTextColor(dc, textColor);
    RECT txtRect = r;
    DrawTextW(dc, text, -1, &txtRect, DT_CENTER | DT_VCENTER | DT_SINGLELINE);
    SelectObject(dc, oldFont);
    DeleteObject(digitFont);

    // Center split-flap hinge line
    int midY = r.top + h / 2;
    RECT hinge = { r.left + 2, midY - 2, r.right - 2, midY + 2 };
    HBRUSH hingeBrush = CreateSolidBrush(p.bg);
    FillRect(dc, &hinge, hingeBrush);
    DeleteObject(hingeBrush);

    if (badge != nullptr) {
        int badgePx = (h / 11 > 14) ? (h / 11) : 14;
        HFONT badgeFont = MakeFont(badgePx, FW_BOLD, L"Segoe UI");
        HGDIOBJ oldBFont = SelectObject(dc, badgeFont);
        SetTextColor(dc, p.accent);
        RECT bRect = { r.left + w / 12, r.top + h / 14, r.right, r.bottom };
        DrawTextW(dc, badge, -1, &bRect, DT_LEFT | DT_TOP | DT_SINGLELINE);
        SelectObject(dc, oldBFont);
        DeleteObject(badgeFont);
    }

    SelectObject(dc, oldPen);
    SelectObject(dc, oldBrush);
    DeleteObject(borderPen);
    DeleteObject(cardBrush);
}

void DrawAnalogDial(
    HDC dc,
    int cx,
    int cy,
    int radius,
    const SYSTEMTIME& st,
    const ThemePalette& p
) {
    HPEN ringPen = CreatePen(PS_SOLID, 3, p.cardBorder);
    HBRUSH dialBrush = CreateSolidBrush(p.cardBottom);
    HGDIOBJ oldPen = SelectObject(dc, ringPen);
    HGDIOBJ oldBrush = SelectObject(dc, dialBrush);
    Ellipse(dc, cx - radius, cy - radius, cx + radius, cy + radius);
    SelectObject(dc, oldPen);
    SelectObject(dc, oldBrush);
    DeleteObject(ringPen);
    DeleteObject(dialBrush);

    const double pi = 3.14159265358979323846;

    for (int i = 0; i < 60; ++i) {
        bool isHour = (i % 5 == 0);
        double ang = (i * 6.0 - 90.0) * (pi / 180.0);
        double outerR = radius - 10.0;
        double innerR = outerR - (isHour ? radius * 0.12 : radius * 0.05);
        int x1 = cx + static_cast<int>(std::cos(ang) * innerR);
        int y1 = cy + static_cast<int>(std::sin(ang) * innerR);
        int x2 = cx + static_cast<int>(std::cos(ang) * outerR);
        int y2 = cy + static_cast<int>(std::sin(ang) * outerR);

        HPEN tickPen = CreatePen(PS_SOLID, isHour ? 4 : 1, isHour ? p.digit : p.muted);
        HGDIOBJ prev = SelectObject(dc, tickPen);
        MoveToEx(dc, x1, y1, nullptr);
        LineTo(dc, x2, y2);
        SelectObject(dc, prev);
        DeleteObject(tickPen);
    }

    double sec = st.wSecond + st.wMilliseconds / 1000.0;
    double min = st.wMinute + sec / 60.0;
    double hr = (st.wHour % 12) + min / 60.0;

    auto drawHand = [&](double deg, double lenRatio, int width, COLORREF col) {
        double ang = (deg - 90.0) * (pi / 180.0);
        int tx = cx + static_cast<int>(std::cos(ang) * (radius * lenRatio));
        int ty = cy + static_cast<int>(std::sin(ang) * (radius * lenRatio));
        int bx = cx - static_cast<int>(std::cos(ang) * (radius * 0.14));
        int by = cy - static_cast<int>(std::sin(ang) * (radius * 0.14));
        HPEN hp = CreatePen(PS_SOLID, width, col);
        HGDIOBJ prev = SelectObject(dc, hp);
        MoveToEx(dc, bx, by, nullptr);
        LineTo(dc, tx, ty);
        SelectObject(dc, prev);
        DeleteObject(hp);
    };

    drawHand(hr * 30.0, 0.52, 8, p.digit);
    drawHand(min * 6.0, 0.74, 5, p.digit);
    drawHand(sec * 6.0, 0.82, 2, p.accent);

    HBRUSH capBrush = CreateSolidBrush(p.accent);
    HPEN capPen = CreatePen(PS_SOLID, 1, p.accent);
    oldPen = SelectObject(dc, capPen);
    oldBrush = SelectObject(dc, capBrush);
    Ellipse(dc, cx - 7, cy - 7, cx + 7, cy + 7);
    SelectObject(dc, oldPen);
    SelectObject(dc, oldBrush);
    DeleteObject(capBrush);
    DeleteObject(capPen);
}

void PaintClock(HWND hwnd, HDC hdc) {
    RECT rc;
    GetClientRect(hwnd, &rc);
    int w = rc.right - rc.left;
    int h = rc.bottom - rc.top;
    if (w <= 0 || h <= 0) return;

    HDC memDC = CreateCompatibleDC(hdc);
    HBITMAP memBmp = CreateCompatibleBitmap(hdc, w, h);
    HGDIOBJ oldBmp = SelectObject(memDC, memBmp);

    const ThemePalette& p = THEMES[g_themeIdx];
    HBRUSH bgBrush = CreateSolidBrush(p.bg);
    FillRect(memDC, &rc, bgBrush);
    DeleteObject(bgBrush);
    SetBkMode(memDC, TRANSPARENT);

    SYSTEMTIME st;
    GetLocalTime(&st);

    int hourVal = g_is24Hour ? st.wHour : (st.wHour % 12 == 0 ? 12 : st.wHour % 12);
    const wchar_t* amPm = (st.wHour < 12) ? L"AM" : L"PM";

    wchar_t hh[8], mm[8], ss[8], dateBuf[96];
    swprintf_s(hh, L"%02d", hourVal);
    swprintf_s(mm, L"%02d", st.wMinute);
    swprintf_s(ss, L"%02d", st.wSecond);
    int dow = (st.wDayOfWeek <= 6) ? st.wDayOfWeek : 0;
    int mon = (st.wMonth >= 1 && st.wMonth <= 12) ? (st.wMonth - 1) : 0;
    swprintf_s(dateBuf, L"%s, %d %s %04d", UZ_WEEKDAYS[dow], st.wDay, UZ_MONTHS[mon], st.wYear);

    // Subtle OLED/LCD burn-in protection shift every 45 seconds
    DWORD elapsedSec = (GetTickCount() - g_startTick) / 1000;
    int shiftIdx = static_cast<int>((elapsedSec / 45) % 7);
    int ox = PIXEL_SHIFT_X[shiftIdx];
    int oy = PIXEL_SHIFT_Y[shiftIdx];

    if (g_style == STYLE_FLIP) {
        int gap = (w / 40 > 14) ? (w / 40) : 14;
        int maxH = static_cast<int>(h * 0.62);
        int cardW = (w - 80 - gap * 2) / 3;
        int mainW = static_cast<int>(cardW * 1.15);
        if (mainW > maxH) mainW = maxH;
        int mainH = mainW;
        int secSize = static_cast<int>(mainH * 0.56);

        int totalW = mainW * 2 + secSize + gap * 2;
        int startX = (w - totalW) / 2 + ox;
        int topY = (h - mainH) / 2 - 26 + oy;

        RECT rH = { startX, topY, startX + mainW, topY + mainH };
        RECT rM = { startX + mainW + gap, topY, startX + mainW * 2 + gap, topY + mainH };
        RECT rS = { startX + mainW * 2 + gap * 2, topY + mainH - secSize, startX + mainW * 2 + gap * 2 + secSize, topY + mainH };

        DrawFlipCard(memDC, rH, hh, g_is24Hour ? nullptr : amPm, p, p.digit);
        DrawFlipCard(memDC, rM, mm, nullptr, p, p.digit);
        DrawFlipCard(memDC, rS, ss, nullptr, p, p.accent);

        int datePx = (h / 22 > 18) ? (h / 22) : 18;
        HFONT dFont = MakeFont(datePx, FW_SEMIBOLD, L"Segoe UI");
        HGDIOBJ oldF = SelectObject(memDC, dFont);
        SetTextColor(memDC, p.muted);
        RECT dRect = { 0, topY + mainH + 26, w, topY + mainH + 26 + datePx + 14 };
        DrawTextW(memDC, dateBuf, -1, &dRect, DT_CENTER | DT_TOP | DT_SINGLELINE);
        SelectObject(memDC, oldF);
        DeleteObject(dFont);
    } else if (g_style == STYLE_MINIMAL) {
        int mainPx = (w / 5 < static_cast<int>(h * 0.45)) ? (w / 5) : static_cast<int>(h * 0.45);
        if (mainPx < 48) mainPx = 48;
        wchar_t timeBuf[24];
        swprintf_s(timeBuf, L"%s:%s:%s", hh, mm, ss);

        HFONT tFont = MakeFont(mainPx, FW_BOLD, L"Consolas");
        HGDIOBJ oldF = SelectObject(memDC, tFont);
        SetTextColor(memDC, p.digit);
        RECT tRect = { ox, oy - 30, w + ox, h + oy - 30 };
        DrawTextW(memDC, timeBuf, -1, &tRect, DT_CENTER | DT_VCENTER | DT_SINGLELINE);
        SelectObject(memDC, oldF);
        DeleteObject(tFont);

        int datePx = (h / 20 > 18) ? (h / 20) : 18;
        HFONT dFont = MakeFont(datePx, FW_SEMIBOLD, L"Segoe UI");
        oldF = SelectObject(memDC, dFont);
        SetTextColor(memDC, p.accent);
        RECT dRect = { ox, h / 2 + mainPx / 2 - 10 + oy, w + ox, h };
        DrawTextW(memDC, dateBuf, -1, &dRect, DT_CENTER | DT_TOP | DT_SINGLELINE);
        SelectObject(memDC, oldF);
        DeleteObject(dFont);
    } else {
        int radius = ((h < w ? h : w) * 34) / 100;
        if (radius < 70) radius = 70;
        int cx = w / 3 + ox;
        int cy = h / 2 + oy;
        DrawAnalogDial(memDC, cx, cy, radius, st, p);

        int rightX = cx + radius + 56;
        int rightW = w - rightX - 32;
        if (rightW > 120) {
            int digPx = (radius * 58) / 100;
            wchar_t hmBuf[16];
            swprintf_s(hmBuf, L"%s:%s", hh, mm);
            HFONT hFont = MakeFont(digPx, FW_BOLD, L"Consolas");
            HGDIOBJ oldF = SelectObject(memDC, hFont);
            SetTextColor(memDC, p.digit);
            RECT rDig = { rightX, cy - digPx - 10, rightX + rightW, cy };
            DrawTextW(memDC, hmBuf, -1, &rDig, DT_LEFT | DT_BOTTOM | DT_SINGLELINE);
            SelectObject(memDC, oldF);
            DeleteObject(hFont);

            int secPx = digPx / 2;
            wchar_t secBuf[16];
            if (g_is24Hour) {
                swprintf_s(secBuf, L":%s", ss);
            } else {
                swprintf_s(secBuf, L":%s %s", ss, amPm);
            }
            HFONT sFont = MakeFont(secPx, FW_BOLD, L"Consolas");
            oldF = SelectObject(memDC, sFont);
            SetTextColor(memDC, p.accent);
            RECT rSec = { rightX, cy + 4, rightX + rightW, cy + secPx + 12 };
            DrawTextW(memDC, secBuf, -1, &rSec, DT_LEFT | DT_TOP | DT_SINGLELINE);
            SelectObject(memDC, oldF);
            DeleteObject(sFont);

            int datePx = (h / 24 > 16) ? (h / 24) : 16;
            HFONT dFont = MakeFont(datePx, FW_SEMIBOLD, L"Segoe UI");
            oldF = SelectObject(memDC, dFont);
            SetTextColor(memDC, p.muted);
            RECT rDate = { rightX, cy + secPx + 24, rightX + rightW, h };
            DrawTextW(memDC, dateBuf, -1, &rDate, DT_LEFT | DT_TOP | DT_SINGLELINE);
            SelectObject(memDC, oldF);
            DeleteObject(dFont);
        }
    }

    if (g_showHint && !g_screensaverMode) {
        HFONT hFont = MakeFont(16, FW_NORMAL, L"Segoe UI");
        HGDIOBJ oldF = SelectObject(memDC, hFont);
        SetTextColor(memDC, p.muted);
        RECT hRect = { 0, h - 42, w, h - 12 };
        DrawTextW(
            memDC,
            L"[1-3] Соат тури   [T] Ранг   [F] 12/24   [F11] Ойна   [H] Яшириш   [ESC] Чиқиш",
            -1,
            &hRect,
            DT_CENTER | DT_BOTTOM | DT_SINGLELINE
        );
        SelectObject(memDC, oldF);
        DeleteObject(hFont);
    }

    BitBlt(hdc, 0, 0, w, h, memDC, 0, 0, SRCCOPY);
    SelectObject(memDC, oldBmp);
    DeleteObject(memBmp);
    DeleteDC(memDC);
}

LRESULT CALLBACK WndProc(HWND hwnd, UINT msg, WPARAM wParam, LPARAM lParam) {
    switch (msg) {
        case WM_CREATE:
            g_startTick = GetTickCount();
            SetThreadExecutionState(ES_CONTINUOUS | ES_DISPLAY_REQUIRED);
            SetTimer(hwnd, 1, 200, nullptr);
            return 0;

        case WM_TIMER:
            InvalidateRect(hwnd, nullptr, FALSE);
            return 0;

        case WM_PAINT: {
            PAINTSTRUCT ps;
            HDC hdc = BeginPaint(hwnd, &ps);
            PaintClock(hwnd, hdc);
            EndPaint(hwnd, &ps);
            return 0;
        }

        case WM_ERASEBKGND:
            return 1;

        case WM_KEYDOWN:
            if (g_screensaverMode) {
                DestroyWindow(hwnd);
                return 0;
            }
            switch (wParam) {
                case VK_ESCAPE:
                case 'Q':
                    DestroyWindow(hwnd);
                    break;
                case '1':
                    g_style = STYLE_FLIP;
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case '2':
                    g_style = STYLE_MINIMAL;
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case '3':
                    g_style = STYLE_ANALOG;
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case 'T':
                    g_themeIdx = (g_themeIdx + 1) % THEME_COUNT;
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case 'F':
                    g_is24Hour = !g_is24Hour;
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case 'H':
                    g_showHint = !g_showHint;
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case VK_F11:
                    ToggleFullscreen(hwnd);
                    break;
            }
            return 0;

        case WM_LBUTTONDOWN:
            if (g_screensaverMode) {
                DestroyWindow(hwnd);
            } else {
                g_showHint = !g_showHint;
                InvalidateRect(hwnd, nullptr, FALSE);
            }
            return 0;

        case WM_RBUTTONDOWN:
            if (!g_screensaverMode) {
                g_themeIdx = (g_themeIdx + 1) % THEME_COUNT;
                InvalidateRect(hwnd, nullptr, FALSE);
            }
            return 0;

        case WM_MOUSEMOVE:
            if (g_screensaverMode) {
                POINT pt;
                GetCursorPos(&pt);
                if (g_initialCursor.x < 0) {
                    g_initialCursor = pt;
                } else {
                    int dx = pt.x - g_initialCursor.x;
                    int dy = pt.y - g_initialCursor.y;
                    if (dx * dx + dy * dy > 144) {
                        DestroyWindow(hwnd);
                    }
                }
            }
            return 0;

        case WM_DESTROY:
            KillTimer(hwnd, 1);
            SetThreadExecutionState(ES_CONTINUOUS);
            PostQuitMessage(0);
            return 0;
    }
    return DefWindowProcW(hwnd, msg, wParam, lParam);
}

} // namespace

int WINAPI wWinMain(HINSTANCE hInstance, HINSTANCE, PWSTR lpCmdLine, int) {
    SetProcessDPIAware();
    if (lpCmdLine != nullptr && (lpCmdLine[0] == L'/' || lpCmdLine[0] == L'-')) {
        wchar_t cmd = lpCmdLine[1];
        if (cmd == L's' || cmd == L'S') {
            g_screensaverMode = true;
            g_showHint = false;
        } else if (cmd == L'p' || cmd == L'P') {
            return 0;
        } else if (cmd == L'c' || cmd == L'C') {
            MessageBoxW(
                nullptr,
                L"Катта Соат Заставкаси\n\nБошқариш тугмалари:\n[1-3] Соат тури\n[T] Ранг мавзуси\n[F] 12/24 соат\n[F11] Тўлиқ экран\n[ESC] Чиқиш",
                L"Катта Соат",
                MB_OK | MB_ICONINFORMATION
            );
            return 0;
        }
    }

    WNDCLASSEXW wc = {};
    wc.cbSize = sizeof(WNDCLASSEXW);
    wc.lpfnWndProc = WndProc;
    wc.hInstance = hInstance;
    wc.hCursor = LoadCursorW(nullptr, IDC_ARROW);
    wc.lpszClassName = L"KattaSoatScreensaverClass";
    if (!RegisterClassExW(&wc)) {
        return 1;
    }

    int sx = GetSystemMetrics(SM_XVIRTUALSCREEN);
    int sy = GetSystemMetrics(SM_YVIRTUALSCREEN);
    int sw = GetSystemMetrics(SM_CXVIRTUALSCREEN);
    int sh = GetSystemMetrics(SM_CYVIRTUALSCREEN);
    if (sw <= 0 || sh <= 0) {
        sw = GetSystemMetrics(SM_CXSCREEN);
        sh = GetSystemMetrics(SM_CYSCREEN);
        sx = 0;
        sy = 0;
    }

    HWND hwnd = CreateWindowExW(
        g_screensaverMode ? WS_EX_TOPMOST : 0,
        wc.lpszClassName,
        L"Катта Соат — Заставка",
        WS_POPUP | WS_VISIBLE,
        sx, sy, sw, sh,
        nullptr, nullptr, hInstance, nullptr
    );
    if (!hwnd) {
        return 1;
    }

    if (g_screensaverMode) {
        ShowCursor(FALSE);
    }

    MSG msg;
    while (GetMessageW(&msg, nullptr, 0, 0)) {
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }

    if (g_screensaverMode) {
        ShowCursor(TRUE);
    }
    return static_cast<int>(msg.wParam);
}
