import { useState } from "react";
import { useTranslation } from "react-i18next";
import { login } from "../api";

// TAP Air Portugal official palette (flytap.com)
const GREEN = "#4CAF1A";
const GREEN_DARK = "#3A8E12";
const DARK = "#1A1A1A";
const GRAY_TEXT = "#6B7280";
const BORDER = "#E5E7EB";
const BG_LEFT = "#F0F7EB";

const styles = {
    body: {
        margin: 0,
        padding: 0,
        minHeight: "100vh",
        display: "flex",
        fontFamily: "'Mulish', sans-serif",
        background: "#FFFFFF",
    },

    // ── Left panel ────────────────────────────────────────
    leftPanel: {
        flex: 1,
        background: BG_LEFT,
        display: "flex",
        flexDirection: "column",
        justifyContent: "space-between",
        padding: "40px 56px",
        position: "relative",
        overflow: "hidden",
    }, 
    leftDecorCircle: {
        position: "absolute",
        bottom: "-120px",
        left: "-80px",
        width: "420px",
        height: "420px",
        borderRadius: "50%",
        background: "rgba(76,175,26,0.10)",
        pointerEvents: "none",
    }, 
    leftDecorCircle2: {
        position: "absolute",
        top: "-60px",
        right: "-100px",
        width: "280px",
        height: "280px",
        borderRadius: "50%",
        background: "rgba(76,175,26,0.07)",
        pointerEvents: "none",
    }, 
    leftBrand: {
        display: "flex", alignItems: "center", gap: "10px", position: "relative", zIndex: 1,
    }, 
    logoImg: {
        height: "44px", objectFit: "contain",
    }, 
    brandSeparator: {
        width: "1px", height: "28px", background: "#C8DFB8",
    }, 
    brandText: {
        display: "flex", flexDirection: "column", lineHeight: 1.2,
    }, 
    brandName: {
        fontSize: "12px", fontWeight: 800, color: DARK, letterSpacing: "1.5px", textTransform: "uppercase",
    }, 
    brandSub: {
        fontSize: "10px",
        fontWeight: 600,
        color: GREEN_DARK,
        letterSpacing: "1px",
        textTransform: "uppercase",
        marginTop: "1px",
    }, 
    leftHero: {
        flex: 1, display: "flex", flexDirection: "column", justifyContent: "center", position: "relative", zIndex: 1,
    }, 
    heroChip: {
        display: "inline-flex",
        alignItems: "center",
        gap: "6px",
        background: "rgba(76,175,26,0.14)",
        color: GREEN_DARK,
        fontSize: "11px",
        fontWeight: 800,
        letterSpacing: "1.5px",
        textTransform: "uppercase",
        padding: "5px 12px",
        borderRadius: "100px",
        marginBottom: "24px",
        width: "fit-content",
    }, 
    chipDot: {
        width: "6px", height: "6px", borderRadius: "50%", background: GREEN, flexShrink: 0,
    }, 
    heroTitle: {
        fontSize: "46px", fontWeight: 900, color: DARK, lineHeight: 1.1, marginBottom: "20px", letterSpacing: "-1px",
    }, 
    heroTitleAccent: {
        color: GREEN,
    }, 
    heroDesc: {
        fontSize: "15px", color: GRAY_TEXT, fontWeight: 400, lineHeight: 1.7, maxWidth: "360px",
    }, 
    leftFooter: {
        fontSize: "11px", color: "#9CA3AF", fontWeight: 600, position: "relative", zIndex: 1,
    },

    // ── Right panel ───────────────────────────────────────
    rightPanel: {
        width: "460px",
        minHeight: "100vh",
        background: "#FFFFFF",
        display: "flex",
        flexDirection: "column",
        justifyContent: "center",
        padding: "56px 52px",
        borderLeft: "1px solid " + BORDER,
        position: "relative",
    }, 
    topBar: {
        position: "absolute", top: 0, left: 0, right: 0, height: "4px", background: GREEN,
    }, 
    formHeader: {
        marginBottom: "36px",
    }, 
    formLabel: {
        fontSize: "11px",
        fontWeight: 800,
        color: GREEN,
        letterSpacing: "2px",
        textTransform: "uppercase",
        marginBottom: "8px",
    }, 
    formTitle: {
        fontSize: "26px", fontWeight: 900, color: DARK, lineHeight: 1.2, letterSpacing: "-0.5px",
    }, 
    fieldGroup: {
        marginBottom: "18px",
    }, 
    label: {
        display: "block",
        fontSize: "11px",
        fontWeight: 800,
        color: "#9CA3AF",
        letterSpacing: "1.5px",
        textTransform: "uppercase",
        marginBottom: "8px",
    }, 
    input: {
        width: "100%",
        padding: "13px 16px",
        background: "#F9FAFB",
        border: "1.5px solid " + BORDER,
        borderRadius: "10px",
        fontFamily: "'Mulish', sans-serif",
        fontSize: "15px",
        fontWeight: 600,
        color: DARK,
        outline: "none",
        boxSizing: "border-box",
        transition: "border-color 0.2s, background 0.2s, box-shadow 0.2s",
    }, 
    inputFocus: {
        borderColor: GREEN, background: "#FFFFFF", boxShadow: "0 0 0 3px rgba(76,175,26,0.12)",
    }, 
    errorBox: {
        background: "#FEF2F2",
        border: "1.5px solid #FECACA",
        borderLeft: "3px solid #EF4444",
        padding: "11px 14px",
        borderRadius: "8px",
        fontSize: "13px",
        color: "#B91C1C",
        fontWeight: 700,
        marginBottom: "4px",
    }, 
    btnSubmit: {
        width: "100%",
        padding: "15px 20px",
        background: GREEN,
        color: "#FFFFFF",
        border: "none",
        borderRadius: "10px",
        fontFamily: "'Mulish', sans-serif",
        fontSize: "15px",
        fontWeight: 900,
        letterSpacing: "0.5px",
        cursor: "pointer",
        marginTop: "28px",
        transition: "background 0.2s, transform 0.15s, box-shadow 0.2s",
        boxShadow: "0 4px 14px rgba(76,175,26,0.30)",
    }, 
    divider: {
        height: "1px", background: BORDER, margin: "28px 0",
    }, 
    rightFooter: {
        display: "flex", alignItems: "center", justifyContent: "space-between",
    }, 
    versionTag: {
        fontSize: "11px", color: "#D1D5DB", fontWeight: 700,
    }, 
    badge: {
        display: "flex",
        alignItems: "center",
        gap: "5px",
        fontSize: "11px",
        color: "#9CA3AF",
        fontWeight: 700,
        background: "#F3F4F6",
        padding: "4px 10px",
        borderRadius: "100px",
    }, 
    badgeDot: {
        width: "5px", height: "5px", borderRadius: "50%", background: GREEN, flexShrink: 0,
    },
};

function Login({onLoginSuccess}) {
    const { t, i18n } = useTranslation();
    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);
    const [focusedField, setFocusedField] = useState(null);

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError("");

        if (!username || !password) {
            setError(t("login.fill_fields"));
            return;
        }

        setLoading(true);
        try {
            const data = await login(username, password);
            localStorage.setItem("stcsm_token", data.token);
            localStorage.setItem("stcsm_user", JSON.stringify({
                username: data.username, role: data.role,
            }));
            onLoginSuccess(data);
        } catch (err) {
            setError(err.message || t("login.invalid_credentials"));
        } finally {
            setLoading(false);
        }
    };

    const inputStyle = (field) => ({
        ...styles.input, ...(focusedField === field ? styles.inputFocus : {}),
    });

    return (<>
        <link
            href="https://fonts.googleapis.com/css2?family=Mulish:wght@400;600;700;800;900&display=swap"
            rel="stylesheet"
        />
        <div style={styles.body}>

            {/* ── Left panel ── */}
            <div style={styles.leftPanel}>
                <div style={styles.leftDecorCircle}/>
                <div style={styles.leftDecorCircle2}/>

                <div style={styles.leftBrand}>
                    <img
                        src="/tap-icon.png"
                        alt="TAP Air Portugal"
                        style={styles.logoImg}
                    />
                    <div style={styles.brandSeparator}/>
                    <div style={styles.brandText}>
                        <span style={styles.brandName}>Air Portugal</span>
                        <span style={styles.brandSub}>Operations Platform</span>
                    </div>
                </div>

                <div style={styles.leftHero}>
                    <div style={styles.heroChip}>
                        <span style={styles.chipDot}/>
                        {t("login.internal_system")}
                    </div>
                    <h1 style={styles.heroTitle}>
                        STCSM<br/>
                        <span style={styles.heroTitleAccent}>Manager</span>
                    </h1>
                    <p style={styles.heroDesc}>
                        {t("login.restricted_desc")}
                    </p>
                </div>

                <div style={styles.leftFooter}>
                    {t("login.copyright")}
                </div>
            </div>

            {/* ── Right panel ── */}
            <div style={styles.rightPanel}>
                <div style={styles.topBar}/>

                {/* Absolute language select */}
                <div style={{ position: "absolute", top: 20, right: 20, zIndex: 10 }}>
                    <select
                        value={i18n.language || "en"}
                        onChange={(e) => {
                            const nextLng = e.target.value;
                            i18n.changeLanguage(nextLng);
                            localStorage.setItem("stcsm_lang", nextLng);
                        }}
                        style={{
                            border: "none",
                            background: "transparent",
                            fontSize: "13px",
                            fontWeight: 800,
                            color: GRAY_TEXT,
                            cursor: "pointer",
                            outline: "none",
                            fontFamily: "inherit"
                        }}
                    >
                        <option value="en">EN</option>
                        <option value="pt">PT</option>
                    </select>
                </div>

                <div style={styles.formHeader}>
                    <p style={styles.formLabel}>{t("login.auth")}</p>
                    <h2 style={styles.formTitle}>{t("login.access_system")}</h2>
                </div>

                <form onSubmit={handleSubmit} noValidate>
                    <div style={styles.fieldGroup}>
                        <label htmlFor="username" style={styles.label}>{t("login.username_field")}</label>
                        <input
                            id="username"
                            type="text"
                            value={username}
                            autoComplete="username"
                            placeholder={t("login.username_placeholder")}
                            onChange={(e) => setUsername(e.target.value)}
                            onFocus={() => setFocusedField("username")}
                            onBlur={() => setFocusedField(null)}
                            style={inputStyle("username")}
                        />
                    </div>

                    <div style={styles.fieldGroup}>
                        <label htmlFor="password" style={styles.label}>{t("login.password_field")}</label>
                        <input
                            id="password"
                            type="password"
                            value={password}
                            autoComplete="current-password"
                            placeholder="••••••••••"
                            onChange={(e) => setPassword(e.target.value)}
                            onFocus={() => setFocusedField("password")}
                            onBlur={() => setFocusedField(null)}
                            style={inputStyle("password")}
                        />
                    </div>

                    {error && <div style={styles.errorBox}>{error}</div>}

                    <button
                        type="submit"
                        disabled={loading}
                        style={{
                            ...styles.btnSubmit,
                            background: loading ? "#9CA3AF" : GREEN,
                            cursor: loading ? "not-allowed" : "pointer",
                            boxShadow: loading ? "none" : "0 4px 14px rgba(76,175,26,0.30)",
                        }}
                        onMouseOver={(e) => {
                            if (!loading) {
                                e.currentTarget.style.background = GREEN_DARK;
                                e.currentTarget.style.transform = "translateY(-1px)";
                            }
                        }}
                        onMouseOut={(e) => {
                            if (!loading) {
                                e.currentTarget.style.background = GREEN;
                                e.currentTarget.style.transform = "translateY(0)";
                            }
                        }}
                    >
                        {loading ? t("login.authenticating") : t("login.login_btn")}
                    </button>
                </form>

                <div style={styles.divider}/>

                <div style={styles.rightFooter}>
                    <span style={styles.versionTag}>v3.0.5</span>
                    <span style={styles.badge}>
                        <span style={styles.badgeDot}/>
                        {t("login.restricted_area")}
                    </span>
                </div>
            </div>

        </div>
    </>);
}
export default Login;
