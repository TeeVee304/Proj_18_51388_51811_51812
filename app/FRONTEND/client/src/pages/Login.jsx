import { useState } from "react";
import { login } from "../api";
import { GREEN } from "../Shared";

export default function Login({ onLoginSuccess }) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      const data = await login(username, password);
      localStorage.setItem("stcsm_token", data.token);
      localStorage.setItem("stcsm_user", JSON.stringify({ 
        username: data.username, 
        role: data.role 
      }));
      onLoginSuccess(data);
    } catch (err) {
      setError(err.message || "Falha na autenticação");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{
      minHeight: "100vh",
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      background: "linear-gradient(135deg, #163008 0%, #0a1a04 100%)",
      fontFamily: "'Mulish', sans-serif"
    }}>
      <div style={{
        background: "white",
        padding: "40px",
        borderRadius: "24px",
        boxShadow: "0 20px 60px rgba(0,0,0,0.3)",
        width: "100%",
        maxWidth: "400px",
        position: "relative",
        overflow: "hidden"
      }}>
        {/* Acento de Design */}
        <div style={{
          position: "absolute",
          top: 0,
          left: 0,
          width: "100%",
          height: "6px",
          background: GREEN
        }} />

        <div style={{ textAlign: "center", marginBottom: "32px" }}>
          <img
            src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhI3nCEjr5r7Q44CgrE6rAWzW7kgXsxtBQ-bnwk6GNdrY6Fg18VpkJ5RynIa4iQPIKbW4tlFndnODJdILrHLNhe-Z_bMoVHLcd7AySxUqcZeBQTjiyMC9Kg-q1X3X8pepA8Vb3KkxOzpN8/s1600/logo_TAP_ME.gif"
            style={{ height: "48px", marginBottom: "16px" }}
            alt="TAP ME"
          />
          <h2 style={{ fontSize: "24px", fontWeight: 900, color: "#1A1A1A", margin: 0 }}>STCSM Manager</h2>
          <p style={{ color: "#888", fontSize: "14px", marginTop: "8px", fontWeight: 600 }}>Identifique-se para aceder ao sistema</p>
        </div>

        <form onSubmit={handleSubmit}>
          <div style={{ marginBottom: "20px" }}>
            <label style={{ display: "block", fontSize: "12px", fontWeight: 800, color: "#AAA", textTransform: "uppercase", marginBottom: "8px", letterSpacing: "0.5px" }}>Utilizador</label>
            <input
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
              style={{
                width: "100%",
                padding: "14px 18px",
                borderRadius: "12px",
                border: "2px solid #EEE",
                outline: "none",
                fontSize: "15px",
                fontWeight: 600,
                transition: "border-color 0.2s"
              }}
              onFocus={(e) => e.target.style.borderColor = GREEN}
              onBlur={(e) => e.target.style.borderColor = "#EEE"}
            />
          </div>

          <div style={{ marginBottom: "24px" }}>
            <label style={{ display: "block", fontSize: "12px", fontWeight: 800, color: "#AAA", textTransform: "uppercase", marginBottom: "8px", letterSpacing: "0.5px" }}>Palavra-passe</label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              style={{
                width: "100%",
                padding: "14px 18px",
                borderRadius: "12px",
                border: "2px solid #EEE",
                outline: "none",
                fontSize: "15px",
                fontWeight: 600,
                transition: "border-color 0.2s"
              }}
              onFocus={(e) => e.target.style.borderColor = GREEN}
              onBlur={(e) => e.target.style.borderColor = "#EEE"}
            />
          </div>

          {error && (
            <div style={{
              background: "#FEECEC",
              color: "#E53535",
              padding: "12px",
              borderRadius: "8px",
              fontSize: "13px",
              fontWeight: 700,
              marginBottom: "20px",
              textAlign: "center",
              border: "1px solid #FCA5A5"
            }}>
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            style={{
              width: "100%",
              background: GREEN,
              color: "white",
              border: "none",
              padding: "16px",
              borderRadius: "12px",
              fontSize: "16px",
              fontWeight: 800,
              cursor: loading ? "not-allowed" : "pointer",
              transition: "transform 0.2s, background 0.2s",
              opacity: loading ? 0.7 : 1
            }}
            onMouseOver={(e) => !loading && (e.target.style.transform = "translateY(-2px)")}
            onMouseOut={(e) => !loading && (e.target.style.transform = "translateY(0)")}
          >
            {loading ? "A entrar..." : "Entrar no Sistema"}
          </button>
        </form>

        <div style={{ textAlign: "center", marginTop: "32px", fontSize: "12px", color: "#BBB", fontWeight: 600 }}>
          v3.0.4 Premium Enterprise Edition
        </div>
      </div>
    </div>
  );
}
