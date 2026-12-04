import React from "react";
import ReactDOM from "react-dom/client";
import App from "./app/App";
import "./styles/global.css";
import "./styles/flows.css";
import "./styles/editorial.css";
import "./styles/landing.css";
import "./styles/readability.css";
import "./styles/tokens.css";
import "./styles/figma.css";
import "./styles/orbit.css";
import "./styles/listening-club.css";

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
);
