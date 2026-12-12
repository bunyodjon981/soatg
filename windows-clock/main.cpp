#ifndef UNICODE
#define UNICODE
#endif
#ifndef _UNICODE
#define _UNICODE
#endif
#define WIN32_LEAN_AND_MEAN

#include <windows.h>
#include <wininet.h>
#include <cmath>
#include <cstdlib>
#include <cstring>
#include <cwchar>
#include <string>

namespace {

constexpr UINT WM_APP_WEATHER_READY = WM_APP + 1;
constexpr UINT WM_APP_AUTO_FLOAT    = WM_APP + 2;
constexpr UINT_PTR TIMER_CLOCK_ID   = 1;
constexpr UINT_PTR TIMER_WEATHER_ID = 2;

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
    { RGB(7, 9, 13),  RGB(28, 35, 50), RGB(20, 26, 38), RGB(42, 52, 72),  RGB(243, 246, 251), RGB(56, 189, 248),  RGB(140, 152, 173) },
    { RGB(5, 10, 20), RGB(15, 32, 56), RGB(10, 23, 42), RGB(30, 58, 95),  RGB(224, 242, 254), RGB(56, 189, 248),  RGB(125, 211, 252) },
    { RGB(13, 9, 5),  RGB(36, 23, 10), RGB(26, 16, 7),  RGB(69, 43, 17),  RGB(254, 243, 199), RGB(251, 191, 36),  RGB(217, 170, 90)  },
    { RGB(4, 13, 10), RGB(11, 37, 27), RGB(8, 28, 20),  RGB(19, 65, 48),  RGB(209, 250, 229), RGB(52, 211, 153),  RGB(110, 231, 183) },
    { RGB(14, 5, 8),  RGB(38, 13, 21), RGB(26, 9, 14),  RGB(72, 24, 38),  RGB(254, 226, 226), RGB(248, 113, 113), RGB(220, 140, 145) }
};
const int THEME_COUNT = sizeof(THEMES) / sizeof(THEMES[0]);

struct CityPreset {
    const wchar_t* name;
    double lat;
    double lon;
};

const CityPreset CITIES[] = {
    { L"Тошкент",   41.2995, 69.2401 },
    { L"Самарқанд", 39.6542, 66.9597 },
    { L"Бухоро",    39.7747, 64.4286 },
    { L"Андижон",   40.7821, 72.3442 },
    { L"Наманган",  40.9983, 71.6726 },
    { L"Фарғона",   40.3842, 71.7843 },
    { L"Қарши",     38.8606, 65.7891 },
    { L"Урганч",    41.5500, 60.6333 },
    { L"Нукус",     42.4531, 59.6103 },
    { L"Навоий",    40.0844, 65.3792 },
    { L"Жиззах",    40.1158, 67.8422 },
    { L"Термиз",    37.2242, 67.2783 }
};
const int CITY_COUNT = sizeof(CITIES) / sizeof(CITIES[0]);

const wchar_t* UZ_WEEKDAYS[] = {
    L"Якшанба", L"Душанба", L"Сешанба", L"Чоршанба", L"Пайшанба", L"Жума", L"Шанба"
};

const wchar_t* UZ_MONTHS[] = {
    L"Январь", L"Февраль", L"Март", L"Апрель", L"Май", L"Июнь",
    L"Июль", L"Август", L"Сентябрь", L"Октябрь", L"Ноябрь", L"Декабрь"
};

struct WeatherData {
    bool valid = false;
    bool loading = true;
    int tempC = 0;
    int humidity = 0;
    int windKmh = 0;
    int weatherCode = 0;
    bool isDay = true;
    wchar_t city[64] = L"Тошкент";
    wchar_t condition[64] = L"Юкланмоқда...";
};

CRITICAL_SECTION g_weatherLock;
WeatherData g_weather;
HWND g_mainHwnd = nullptr;

int g_style = STYLE_FLIP;
int g_themeIdx = 0;
int g_cityIdx = 0;
bool g_customCityFromIp = false;
double g_activeLat = 41.2995;
double g_activeLon = 69.2401;
wchar_t g_activeCity[64] = L"Тошкент";

bool g_is24Hour = true;
bool g_showHint = true;
bool g_isFullscreen = true;
bool g_isMiniWidget = false;
bool g_alwaysOnTop = true;
bool g_autoFloatOnLeave = true;
bool g_suppressAutoFloat = false;
bool g_screensaverMode = false;

POINT g_initialCursor = { -1, -1 };
DWORD g_startTick = 0;
RECT g_miniRect = { 0, 0, 0, 0 };
bool g_hasMiniPos = false;

const int PIXEL_SHIFT_X[] = { 0, 6, 10, 4, -6, -10, -4 };
const int PIXEL_SHIFT_Y[] = { 0, -4, 4, 8, 6, -2, -8 };

void DescribeWeatherCode(int code, wchar_t* outBuf, size_t outCount) {
    const wchar_t* label = L"Булутли";
    if (code == 0) label = L"Очиқ осмон";
    else if (code == 1) label = L"Асосан очиқ";
    else if (code == 2) label = L"Қисман булутли";
    else if (code == 3) label = L"Булутли";
    else if (code == 45 || code == 48) label = L"Туман";
    else if (code >= 51 && code <= 57) label = L"Майда ёмғир";
    else if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) label = L"Ёмғир";
    else if ((code >= 71 && code <= 77) || code == 85 || code == 86) label = L"Қор";
    else if (code >= 95) label = L"Момақалдироқ";
    wcsncpy_s(outBuf, outCount, label, _TRUNCATE);
}

std::string HttpGetUtf8(const wchar_t* url) {
    std::string result;
    HINTERNET hNet = InternetOpenW(L"KattaSoatWin32/1.0", INTERNET_OPEN_TYPE_PRECONFIG, nullptr, nullptr, 0);
    if (!hNet) return result;

    DWORD timeoutMs = 8000;
    InternetSetOptionW(hNet, INTERNET_OPTION_CONNECT_TIMEOUT, &timeoutMs, sizeof(timeoutMs));
    InternetSetOptionW(hNet, INTERNET_OPTION_RECEIVE_TIMEOUT, &timeoutMs, sizeof(timeoutMs));

    HINTERNET hUrl = InternetOpenUrlW(
        hNet, url, nullptr, 0,
        INTERNET_FLAG_RELOAD | INTERNET_FLAG_NO_CACHE_WRITE | INTERNET_FLAG_SECURE,
        0
    );
    if (hUrl) {
        char buf[4096];
        DWORD bytesRead = 0;
        while (InternetReadFile(hUrl, buf, sizeof(buf), &bytesRead) && bytesRead > 0) {
            result.append(buf, bytesRead);
            if (result.size() > 262144) break;
        }
        InternetCloseHandle(hUrl);
    }
    InternetCloseHandle(hNet);
    return result;
}

bool ExtractJsonNumber(const std::string& json, size_t startPos, const char* key, double& outVal) {
    std::string pattern = std::string("\"") + key + "\":";
    size_t pos = json.find(pattern, startPos);
    if (pos == std::string::npos) return false;
    pos += pattern.size();
    while (pos < json.size() && (json[pos] == ' ' || json[pos] == '\t')) ++pos;
    if (pos >= json.size()) return false;
    const char* startPtr = json.c_str() + pos;
    char* endPtr = nullptr;
    double val = std::strtod(startPtr, &endPtr);
    if (endPtr == startPtr) return false;
    outVal = val;
    return true;
}

bool ExtractJsonString(const std::string& json, size_t startPos, const char* key, std::string& outVal) {
    std::string pattern = std::string("\"") + key + "\":\"";
    size_t pos = json.find(pattern, startPos);
    if (pos == std::string::npos) return false;
    pos += pattern.size();
    size_t endPos = json.find('"', pos);
    if (endPos == std::string::npos) return false;
    outVal = json.substr(pos, endPos - pos);
    return true;
}

struct FetchParams {
    double lat;
    double lon;
    wchar_t city[64];
    bool tryAutoIp;
};

DWORD WINAPI WeatherFetchThread(LPVOID lpParam) {
    FetchParams* params = static_cast<FetchParams*>(lpParam);
    double lat = params->lat;
    double lon = params->lon;
    wchar_t city[64];
    wcsncpy_s(city, params->city, _TRUNCATE);
    bool tryIp = params->tryAutoIp;
    delete params;

    if (tryIp) {
        std::string ipJson = HttpGetUtf8(L"https://ipwho.is/");
        if (!ipJson.empty() && ipJson.find("\"success\":true") != std::string::npos) {
            double ipLat = 0.0, ipLon = 0.0;
            std::string ipCity;
            if (ExtractJsonNumber(ipJson, 0, "latitude", ipLat) &&
                ExtractJsonNumber(ipJson, 0, "longitude", ipLon) &&
                ExtractJsonString(ipJson, 0, "city", ipCity) && !ipCity.empty()) {
                lat = ipLat;
                lon = ipLon;
                MultiByteToWideChar(CP_UTF8, 0, ipCity.c_str(), -1, city, 64);
                EnterCriticalSection(&g_weatherLock);
                g_activeLat = lat;
                g_activeLon = lon;
                wcsncpy_s(g_activeCity, city, _TRUNCATE);
                g_customCityFromIp = true;
                LeaveCriticalSection(&g_weatherLock);
            }
        }
    }

    wchar_t url[512];
    swprintf_s(
        url,
        L"https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code,is_day&timezone=auto",
        lat, lon
    );

    std::string json = HttpGetUtf8(url);
    size_t currentObjPos = json.find("\"current\":{");
    if (currentObjPos == std::string::npos) {
        currentObjPos = json.find("\"current\": {");
    }

    bool ok = false;
    WeatherData next;
    wcsncpy_s(next.city, city, _TRUNCATE);
    next.loading = false;

    if (currentObjPos != std::string::npos) {
        double tempD = 0.0, humD = 0.0, windD = 0.0, codeD = 0.0, dayD = 1.0;
        if (ExtractJsonNumber(json, currentObjPos, "temperature_2m", tempD)) {
            ExtractJsonNumber(json, currentObjPos, "relative_humidity_2m", humD);
            ExtractJsonNumber(json, currentObjPos, "wind_speed_10m", windD);
            ExtractJsonNumber(json, currentObjPos, "weather_code", codeD);
            ExtractJsonNumber(json, currentObjPos, "is_day", dayD);

            next.valid = true;
            next.tempC = static_cast<int>(std::lround(tempD));
            next.humidity = static_cast<int>(std::lround(humD));
            next.windKmh = static_cast<int>(std::lround(windD));
            next.weatherCode = static_cast<int>(std::lround(codeD));
            next.isDay = (static_cast<int>(std::lround(dayD)) == 1);
            DescribeWeatherCode(next.weatherCode, next.condition, 64);
            ok = true;
        }
    }

    EnterCriticalSection(&g_weatherLock);
    if (ok) {
        g_weather = next;
    } else {
        g_weather.loading = false;
        wcsncpy_s(g_weather.city, city, _TRUNCATE);
        if (!g_weather.valid) {
            wcsncpy_s(g_weather.condition, L"Офлайн", _TRUNCATE);
        }
    }
    LeaveCriticalSection(&g_weatherLock);

    if (g_mainHwnd) {
        PostMessageW(g_mainHwnd, WM_APP_WEATHER_READY, 0, 0);
    }
    return 0;
}

void StartWeatherFetch(bool tryAutoIp) {
    FetchParams* p = new FetchParams();
    EnterCriticalSection(&g_weatherLock);
    p->lat = g_activeLat;
    p->lon = g_activeLon;
    wcsncpy_s(p->city, g_activeCity, _TRUNCATE);
    g_weather.loading = true;
    LeaveCriticalSection(&g_weatherLock);
    p->tryAutoIp = tryAutoIp;

    HANDLE hThread = CreateThread(nullptr, 0, WeatherFetchThread, p, 0, nullptr);
    if (hThread) {
        CloseHandle(hThread);
    } else {
        delete p;
    }
}

HFONT MakeFont(int heightPx, int weight, const wchar_t* face) {
    return CreateFontW(
        heightPx, 0, 0, 0, weight, FALSE, FALSE, FALSE,
        DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS,
        CLEARTYPE_QUALITY, DEFAULT_PITCH | FF_DONTCARE, face
    );
}

void EnterMiniWidgetMode(HWND hwnd) {
    if (g_isMiniWidget) return;
    g_suppressAutoFloat = true;
    g_isMiniWidget = true;
    g_isFullscreen = false;

    int miniW = 350;
    int miniH = 144;
    if (!g_hasMiniPos) {
        RECT workArea = {};
        SystemParametersInfoW(SPI_GETWORKAREA, 0, &workArea, 0);
        g_miniRect.right = workArea.right - 20;
        g_miniRect.top = workArea.top + 20;
        g_miniRect.left = g_miniRect.right - miniW;
        g_miniRect.bottom = g_miniRect.top + miniH;
        g_hasMiniPos = true;
    }

    SetWindowLongPtrW(hwnd, GWL_STYLE, static_cast<LONG_PTR>(WS_POPUP | WS_VISIBLE));
    SetWindowLongPtrW(hwnd, GWL_EXSTYLE, static_cast<LONG_PTR>(WS_EX_TOPMOST | WS_EX_TOOLWINDOW));
    SetWindowPos(
        hwnd, HWND_TOPMOST,
        g_miniRect.left, g_miniRect.top,
        g_miniRect.right - g_miniRect.left,
        g_miniRect.bottom - g_miniRect.top,
        SWP_FRAMECHANGED | SWP_SHOWWINDOW | SWP_NOACTIVATE
    );
    g_suppressAutoFloat = false;
    InvalidateRect(hwnd, nullptr, FALSE);
}

void EnterFullscreenMode(HWND hwnd) {
    g_suppressAutoFloat = true;
    if (g_isMiniWidget) {
        GetWindowRect(hwnd, &g_miniRect);
        g_hasMiniPos = true;
    }
    g_isMiniWidget = false;
    g_isFullscreen = true;

    MONITORINFO mi = { sizeof(mi) };
    GetMonitorInfoW(MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST), &mi);

    SetWindowLongPtrW(hwnd, GWL_STYLE, static_cast<LONG_PTR>(WS_POPUP | WS_VISIBLE));
    SetWindowLongPtrW(hwnd, GWL_EXSTYLE, static_cast<LONG_PTR>(g_alwaysOnTop ? WS_EX_TOPMOST : 0));
    SetWindowPos(
        hwnd, g_alwaysOnTop ? HWND_TOPMOST : HWND_TOP,
        mi.rcMonitor.left, mi.rcMonitor.top,
        mi.rcMonitor.right - mi.rcMonitor.left,
        mi.rcMonitor.bottom - mi.rcMonitor.top,
        SWP_FRAMECHANGED | SWP_SHOWWINDOW
    );
    g_suppressAutoFloat = false;
    InvalidateRect(hwnd, nullptr, FALSE);
}

void DrawWeatherIcon(HDC dc, int cx, int cy, int size, int code, bool isDay, const ThemePalette& p) {
    int r = size / 3;
    bool isRain = (code >= 51 && code <= 67) || (code >= 80 && code <= 82);
    bool isSnow = (code >= 71 && code <= 77) || code == 85 || code == 86;
    bool isStorm = (code >= 95);
    bool isClear = (code == 0 || code == 1);
    bool isPartly = (code == 2);

    if (isClear || isPartly) {
        COLORREF sunCol = isDay ? RGB(251, 191, 36) : p.accent;
        HPEN pen = CreatePen(PS_SOLID, 2, sunCol);
        HBRUSH br = CreateSolidBrush(sunCol);
        HGDIOBJ op = SelectObject(dc, pen);
        HGDIOBJ ob = SelectObject(dc, br);
        int sunX = isPartly ? cx - r / 2 : cx;
        int sunY = isPartly ? cy - r / 3 : cy;
        Ellipse(dc, sunX - r, sunY - r, sunX + r, sunY + r);
        if (isDay) {
            const double pi = 3.14159265358979323846;
            for (int i = 0; i < 8; ++i) {
                double a = i * (pi / 4.0);
                int x1 = sunX + static_cast<int>(std::cos(a) * (r + 3));
                int y1 = sunY + static_cast<int>(std::sin(a) * (r + 3));
                int x2 = sunX + static_cast<int>(std::cos(a) * (r + 7));
                int y2 = sunY + static_cast<int>(std::sin(a) * (r + 7));
                MoveToEx(dc, x1, y1, nullptr);
                LineTo(dc, x2, y2);
            }
        }
        SelectObject(dc, op);
        SelectObject(dc, ob);
        DeleteObject(pen);
        DeleteObject(br);
    }

    if (!isClear) {
        HPEN cPen = CreatePen(PS_SOLID, 2, p.digit);
        HBRUSH cBr = CreateSolidBrush(p.cardTop);
        HGDIOBJ op = SelectObject(dc, cPen);
        HGDIOBJ ob = SelectObject(dc, cBr);
        int cw = static_cast<int>(size * 0.78);
        int ch = static_cast<int>(size * 0.42);
        int top = cy - ch / 3;
        RoundRect(dc, cx - cw / 2, top, cx + cw / 2, top + ch, ch, ch);
        Ellipse(dc, cx - cw / 4, top - ch / 2, cx + cw / 4, top + ch / 2);
        SelectObject(dc, op);
        SelectObject(dc, ob);
        DeleteObject(cPen);
        DeleteObject(cBr);

        if (isRain || isStorm) {
            HPEN rPen = CreatePen(PS_SOLID, 2, p.accent);
            HGDIOBJ rp = SelectObject(dc, rPen);
            for (int dx = -r; dx <= r; dx += r) {
                MoveToEx(dc, cx + dx, top + ch + 2, nullptr);
                LineTo(dc, cx + dx - 3, top + ch + 9);
            }
            SelectObject(dc, rp);
            DeleteObject(rPen);
        } else if (isSnow) {
            HPEN sPen = CreatePen(PS_SOLID, 2, p.digit);
            HGDIOBJ sp = SelectObject(dc, sPen);
            for (int dx = -r; dx <= r; dx += r) {
                Ellipse(dc, cx + dx - 2, top + ch + 3, cx + dx + 2, top + ch + 7);
            }
            SelectObject(dc, sp);
            DeleteObject(sPen);
        }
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

    RECT topHalf = { r.left + 2, r.top + 2, r.right - 2, r.top + h / 2 };
    HBRUSH topBrush = CreateSolidBrush(p.cardTop);
    FillRect(dc, &topHalf, topBrush);
    DeleteObject(topBrush);

    int fontPx = static_cast<int>(h * 0.66);
    HFONT digitFont = MakeFont(fontPx, FW_BOLD, L"Consolas");
    HGDIOBJ oldFont = SelectObject(dc, digitFont);
    SetTextColor(dc, textColor);
    RECT txtRect = r;
    DrawTextW(dc, text, -1, &txtRect, DT_CENTER | DT_VCENTER | DT_SINGLELINE);
    SelectObject(dc, oldFont);
    DeleteObject(digitFont);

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

void PaintMiniWidget(HWND hwnd, HDC memDC, int w, int h, const SYSTEMTIME& st, const ThemePalette& p, const WeatherData& wd) {
    HPEN borderPen = CreatePen(PS_SOLID, 2, p.cardBorder);
    HBRUSH cardBr = CreateSolidBrush(p.cardBottom);
    HGDIOBJ op = SelectObject(memDC, borderPen);
    HGDIOBJ ob = SelectObject(memDC, cardBr);
    RoundRect(memDC, 1, 1, w - 1, h - 1, 22, 22);
    SelectObject(memDC, op);
    SelectObject(memDC, ob);
    DeleteObject(borderPen);
    DeleteObject(cardBr);

    int hourVal = g_is24Hour ? st.wHour : (st.wHour % 12 == 0 ? 12 : st.wHour % 12);
    wchar_t timeBuf[24];
    swprintf_s(timeBuf, L"%02d:%02d:%02d", hourVal, st.wMinute, st.wSecond);

    HFONT timeFont = MakeFont(46, FW_BOLD, L"Consolas");
    HGDIOBJ of = SelectObject(memDC, timeFont);
    SetTextColor(memDC, p.digit);
    RECT rTime = { 18, 12, w - 120, 68 };
    DrawTextW(memDC, timeBuf, -1, &rTime, DT_LEFT | DT_VCENTER | DT_SINGLELINE);
    SelectObject(memDC, of);
    DeleteObject(timeFont);

    int dow = (st.wDayOfWeek <= 6) ? st.wDayOfWeek : 0;
    int mon = (st.wMonth >= 1 && st.wMonth <= 12) ? (st.wMonth - 1) : 0;
    wchar_t subBuf[128];
    if (wd.valid) {
        swprintf_s(subBuf, L"%s, %d %s • %s (%s)", UZ_WEEKDAYS[dow], st.wDay, UZ_MONTHS[mon], wd.city, wd.condition);
    } else {
        swprintf_s(subBuf, L"%s, %d %s • %s", UZ_WEEKDAYS[dow], st.wDay, UZ_MONTHS[mon], wd.city);
    }
    HFONT subFont = MakeFont(15, FW_SEMIBOLD, L"Segoe UI");
    of = SelectObject(memDC, subFont);
    SetTextColor(memDC, p.muted);
    RECT rSub = { 20, 72, w - 16, 102 };
    DrawTextW(memDC, subBuf, -1, &rSub, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_END_ELLIPSIS);
    SelectObject(memDC, of);
    DeleteObject(subFont);

    HFONT hintFont = MakeFont(13, FW_NORMAL, L"Segoe UI");
    of = SelectObject(memDC, hintFont);
    SetTextColor(memDC, p.muted);
    RECT rHint = { 20, 106, w - 16, h - 10 };
    DrawTextW(memDC, L"Икки марта босинг: Катта экран  |  Суринг  |  ESC: Чиқиш", -1, &rHint, DT_LEFT | DT_VCENTER | DT_SINGLELINE);
    SelectObject(memDC, of);
    DeleteObject(hintFont);

    if (wd.valid) {
        DrawWeatherIcon(memDC, w - 78, 36, 36, wd.weatherCode, wd.isDay, p);
        wchar_t tempBuf[16];
        swprintf_s(tempBuf, L"%s%d°", wd.tempC > 0 ? L"+" : L"", wd.tempC);
        HFONT tFont = MakeFont(34, FW_BOLD, L"Consolas");
        of = SelectObject(memDC, tFont);
        SetTextColor(memDC, p.accent);
        RECT rTemp = { w - 95, 16, w - 14, 64 };
        DrawTextW(memDC, tempBuf, -1, &rTemp, DT_RIGHT | DT_VCENTER | DT_SINGLELINE);
        SelectObject(memDC, of);
        DeleteObject(tFont);
    }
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

    WeatherData wd;
    EnterCriticalSection(&g_weatherLock);
    wd = g_weather;
    LeaveCriticalSection(&g_weatherLock);

    if (g_isMiniWidget) {
        PaintMiniWidget(hwnd, memDC, w, h, st, p, wd);
        BitBlt(hdc, 0, 0, w, h, memDC, 0, 0, SRCCOPY);
        SelectObject(memDC, oldBmp);
        DeleteObject(memBmp);
        DeleteDC(memDC);
        return;
    }

    int hourVal = g_is24Hour ? st.wHour : (st.wHour % 12 == 0 ? 12 : st.wHour % 12);
    const wchar_t* amPm = (st.wHour < 12) ? L"AM" : L"PM";

    wchar_t hh[8], mm[8], ss[8], dateBuf[96];
    swprintf_s(hh, L"%02d", hourVal);
    swprintf_s(mm, L"%02d", st.wMinute);
    swprintf_s(ss, L"%02d", st.wSecond);
    int dow = (st.wDayOfWeek <= 6) ? st.wDayOfWeek : 0;
    int mon = (st.wMonth >= 1 && st.wMonth <= 12) ? (st.wMonth - 1) : 0;
    swprintf_s(dateBuf, L"%s, %d %s %04d", UZ_WEEKDAYS[dow], st.wDay, UZ_MONTHS[mon], st.wYear);

    DWORD elapsedSec = (GetTickCount() - g_startTick) / 1000;
    int shiftIdx = static_cast<int>((elapsedSec / 45) % 7);
    int ox = PIXEL_SHIFT_X[shiftIdx];
    int oy = PIXEL_SHIFT_Y[shiftIdx];

    int weatherAreaTop = h - 138 + oy;

    if (g_style == STYLE_FLIP) {
        int gap = (w / 40 > 14) ? (w / 40) : 14;
        int maxH = static_cast<int>(h * 0.54);
        int cardW = (w - 80 - gap * 2) / 3;
        int mainW = static_cast<int>(cardW * 1.12);
        if (mainW > maxH) mainW = maxH;
        int mainH = mainW;
        int secSize = static_cast<int>(mainH * 0.56);

        int totalW = mainW * 2 + secSize + gap * 2;
        int startX = (w - totalW) / 2 + ox;
        int topY = (h - mainH) / 2 - 54 + oy;

        RECT rH = { startX, topY, startX + mainW, topY + mainH };
        RECT rM = { startX + mainW + gap, topY, startX + mainW * 2 + gap, topY + mainH };
        RECT rS = { startX + mainW * 2 + gap * 2, topY + mainH - secSize, startX + mainW * 2 + gap * 2 + secSize, topY + mainH };

        DrawFlipCard(memDC, rH, hh, g_is24Hour ? nullptr : amPm, p, p.digit);
        DrawFlipCard(memDC, rM, mm, nullptr, p, p.digit);
        DrawFlipCard(memDC, rS, ss, nullptr, p, p.accent);

        int datePx = (h / 24 > 18) ? (h / 24) : 18;
        HFONT dFont = MakeFont(datePx, FW_SEMIBOLD, L"Segoe UI");
        HGDIOBJ oldF = SelectObject(memDC, dFont);
        SetTextColor(memDC, p.muted);
        RECT dRect = { 0, topY + mainH + 18, w, topY + mainH + 18 + datePx + 12 };
        DrawTextW(memDC, dateBuf, -1, &dRect, DT_CENTER | DT_TOP | DT_SINGLELINE);
        SelectObject(memDC, oldF);
        DeleteObject(dFont);
        weatherAreaTop = topY + mainH + datePx + 42;
    } else if (g_style == STYLE_MINIMAL) {
        int mainPx = (w / 5 < static_cast<int>(h * 0.42)) ? (w / 5) : static_cast<int>(h * 0.42);
        if (mainPx < 48) mainPx = 48;
        wchar_t timeBuf[24];
        swprintf_s(timeBuf, L"%s:%s:%s", hh, mm, ss);

        HFONT tFont = MakeFont(mainPx, FW_BOLD, L"Consolas");
        HGDIOBJ oldF = SelectObject(memDC, tFont);
        SetTextColor(memDC, p.digit);
        RECT tRect = { ox, oy - 56, w + ox, h + oy - 56 };
        DrawTextW(memDC, timeBuf, -1, &tRect, DT_CENTER | DT_VCENTER | DT_SINGLELINE);
        SelectObject(memDC, oldF);
        DeleteObject(tFont);

        int datePx = (h / 22 > 18) ? (h / 22) : 18;
        HFONT dFont = MakeFont(datePx, FW_SEMIBOLD, L"Segoe UI");
        oldF = SelectObject(memDC, dFont);
        SetTextColor(memDC, p.accent);
        int dateTop = h / 2 + mainPx / 2 - 40 + oy;
        RECT dRect = { ox, dateTop, w + ox, h };
        DrawTextW(memDC, dateBuf, -1, &dRect, DT_CENTER | DT_TOP | DT_SINGLELINE);
        SelectObject(memDC, oldF);
        DeleteObject(dFont);
        weatherAreaTop = dateTop + datePx + 22;
    } else {
        int radius = ((h < w ? h : w) * 30) / 100;
        if (radius < 70) radius = 70;
        int cx = w / 3 + ox;
        int cy = h / 2 - 28 + oy;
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
            if (g_is24Hour) swprintf_s(secBuf, L":%s", ss);
            else swprintf_s(secBuf, L":%s %s", ss, amPm);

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
        weatherAreaTop = cy + radius + 24;
    }

    // Weather pill card centered at bottom
    if (weatherAreaTop > h - 125) weatherAreaTop = h - 125;
    int pillW = (w < 640) ? (w - 48) : 520;
    int pillH = 62;
    int pillX = (w - pillW) / 2 + ox;
    RECT pillRect = { pillX, weatherAreaTop, pillX + pillW, weatherAreaTop + pillH };

    HPEN wPen = CreatePen(PS_SOLID, 1, p.cardBorder);
    HBRUSH wBr = CreateSolidBrush(p.cardBottom);
    HGDIOBJ op = SelectObject(memDC, wPen);
    HGDIOBJ ob = SelectObject(memDC, wBr);
    RoundRect(memDC, pillRect.left, pillRect.top, pillRect.right, pillRect.bottom, 30, 30);
    SelectObject(memDC, op);
    SelectObject(memDC, ob);
    DeleteObject(wPen);
    DeleteObject(wBr);

    if (wd.valid) {
        DrawWeatherIcon(memDC, pillRect.left + 38, pillRect.top + pillH / 2, 34, wd.weatherCode, wd.isDay, p);
        wchar_t wText[160];
        swprintf_s(
            wText,
            L"%s%d°C   •   %s   •   %s   |   Намлик: %d%%   Шамол: %d км/с",
            wd.tempC > 0 ? L"+" : L"",
            wd.tempC, wd.condition, wd.city, wd.humidity, wd.windKmh
        );
        HFONT wFont = MakeFont(20, FW_SEMIBOLD, L"Segoe UI");
        HGDIOBJ oldWF = SelectObject(memDC, wFont);
        SetTextColor(memDC, p.digit);
        RECT wTxtRect = { pillRect.left + 64, pillRect.top, pillRect.right - 16, pillRect.bottom };
        DrawTextW(memDC, wText, -1, &wTxtRect, DT_CENTER | DT_VCENTER | DT_SINGLELINE | DT_END_ELLIPSIS);
        SelectObject(memDC, oldWF);
        DeleteObject(wFont);
    } else {
        wchar_t wText[128];
        swprintf_s(wText, L"%s: %s (R — янгилаш)", wd.city, wd.loading ? L"Об-ҳаво юкланмоқда..." : wd.condition);
        HFONT wFont = MakeFont(18, FW_SEMIBOLD, L"Segoe UI");
        HGDIOBJ oldWF = SelectObject(memDC, wFont);
        SetTextColor(memDC, p.muted);
        DrawTextW(memDC, wText, -1, &pillRect, DT_CENTER | DT_VCENTER | DT_SINGLELINE);
        SelectObject(memDC, oldWF);
        DeleteObject(wFont);
    }

    if (g_showHint && !g_screensaverMode) {
        HFONT hFont = MakeFont(15, FW_NORMAL, L"Segoe UI");
        HGDIOBJ oldF = SelectObject(memDC, hFont);
        SetTextColor(memDC, p.muted);
        RECT hRect = { 0, h - 38, w, h - 10 };
        DrawTextW(
            memDC,
            L"[1-3] Соат   [T] Ранг   [C] Шаҳар   [R] Об-ҳаво   [M] Кичик ойна   [F] 12/24   [ESC] Чиқиш",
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
            SetTimer(hwnd, TIMER_CLOCK_ID, 200, nullptr);
            SetTimer(hwnd, TIMER_WEATHER_ID, 15 * 60 * 1000, nullptr);
            StartWeatherFetch(true);
            return 0;

        case WM_TIMER:
            if (wParam == TIMER_CLOCK_ID) {
                InvalidateRect(hwnd, nullptr, FALSE);
            } else if (wParam == TIMER_WEATHER_ID) {
                StartWeatherFetch(false);
            }
            return 0;

        case WM_APP_WEATHER_READY:
            InvalidateRect(hwnd, nullptr, FALSE);
            return 0;

        case WM_APP_AUTO_FLOAT:
            if (!g_screensaverMode && g_autoFloatOnLeave && !g_isMiniWidget) {
                EnterMiniWidgetMode(hwnd);
            }
            return 0;

        case WM_ACTIVATE:
            if (LOWORD(wParam) == WA_INACTIVE && !g_suppressAutoFloat &&
                !g_screensaverMode && g_autoFloatOnLeave && !g_isMiniWidget) {
                PostMessageW(hwnd, WM_APP_AUTO_FLOAT, 0, 0);
            }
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
                case 'C':
                    g_cityIdx = (g_cityIdx + 1) % CITY_COUNT;
                    EnterCriticalSection(&g_weatherLock);
                    g_activeLat = CITIES[g_cityIdx].lat;
                    g_activeLon = CITIES[g_cityIdx].lon;
                    wcsncpy_s(g_activeCity, CITIES[g_cityIdx].name, _TRUNCATE);
                    g_customCityFromIp = false;
                    LeaveCriticalSection(&g_weatherLock);
                    StartWeatherFetch(false);
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case 'R':
                    StartWeatherFetch(false);
                    InvalidateRect(hwnd, nullptr, FALSE);
                    break;
                case 'M':
                    if (g_isMiniWidget) EnterFullscreenMode(hwnd);
                    else EnterMiniWidgetMode(hwnd);
                    break;
                case 'P':
                    g_alwaysOnTop = !g_alwaysOnTop;
                    SetWindowPos(
                        hwnd, g_alwaysOnTop ? HWND_TOPMOST : HWND_NOTOPMOST,
                        0, 0, 0, 0, SWP_NOMOVE | SWP_NOSIZE | SWP_NOACTIVATE
                    );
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
                    if (g_isMiniWidget) EnterFullscreenMode(hwnd);
                    else EnterMiniWidgetMode(hwnd);
                    break;
            }
            return 0;

        case WM_LBUTTONDBLCLK:
            if (!g_screensaverMode) {
                if (g_isMiniWidget) EnterFullscreenMode(hwnd);
                else EnterMiniWidgetMode(hwnd);
            }
            return 0;

        case WM_LBUTTONDOWN:
            if (g_screensaverMode) {
                DestroyWindow(hwnd);
            } else if (g_isMiniWidget) {
                ReleaseCapture();
                SendMessageW(hwnd, WM_NCLBUTTONDOWN, HTCAPTION, 0);
                GetWindowRect(hwnd, &g_miniRect);
                g_hasMiniPos = true;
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
            KillTimer(hwnd, TIMER_CLOCK_ID);
            KillTimer(hwnd, TIMER_WEATHER_ID);
            SetThreadExecutionState(ES_CONTINUOUS);
            PostQuitMessage(0);
            return 0;
    }
    return DefWindowProcW(hwnd, msg, wParam, lParam);
}

} // namespace

int WINAPI wWinMain(HINSTANCE hInstance, HINSTANCE, PWSTR lpCmdLine, int) {
    SetProcessDPIAware();
    InitializeCriticalSection(&g_weatherLock);

    if (lpCmdLine != nullptr && (lpCmdLine[0] == L'/' || lpCmdLine[0] == L'-')) {
        wchar_t cmd = lpCmdLine[1];
        if (cmd == L's' || cmd == L'S') {
            g_screensaverMode = true;
            g_showHint = false;
            g_autoFloatOnLeave = false;
        } else if (cmd == L'p' || cmd == L'P') {
            DeleteCriticalSection(&g_weatherLock);
            return 0;
        } else if (cmd == L'c' || cmd == L'C') {
            MessageBoxW(
                nullptr,
                L"Катта Соат ва Об-ҳаво\n\n[1-3] Соат тури\n[T] Ранг\n[C] Шаҳарни алмаштириш\n[R] Об-ҳавони янгилаш\n[M] Кичик ойна (ҳамма иловалар устида)\n[ESC] Чиқиш",
                L"Катта Соат",
                MB_OK | MB_ICONINFORMATION
            );
            DeleteCriticalSection(&g_weatherLock);
            return 0;
        }
    }

    WNDCLASSEXW wc = {};
    wc.cbSize = sizeof(WNDCLASSEXW);
    wc.style = CS_DBLCLKS;
    wc.lpfnWndProc = WndProc;
    wc.hInstance = hInstance;
    wc.hCursor = LoadCursorW(nullptr, IDC_ARROW);
    wc.lpszClassName = L"KattaSoatWeatherClass";
    if (!RegisterClassExW(&wc)) {
        DeleteCriticalSection(&g_weatherLock);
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
        WS_EX_TOPMOST,
        wc.lpszClassName,
        L"Катта Соат ва Об-ҳаво",
        WS_POPUP | WS_VISIBLE,
        sx, sy, sw, sh,
        nullptr, nullptr, hInstance, nullptr
    );
    if (!hwnd) {
        DeleteCriticalSection(&g_weatherLock);
        return 1;
    }
    g_mainHwnd = hwnd;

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
    DeleteCriticalSection(&g_weatherLock);
    return static_cast<int>(msg.wParam);
}
