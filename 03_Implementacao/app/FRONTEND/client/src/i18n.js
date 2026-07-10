import i18n from "i18next";
import { initReactI18next } from "react-i18next";

import enTranslations from "./locales/en.json";
import ptTranslations from "./locales/pt.json";

i18n
  .use(initReactI18next)
  .init({
    resources: {
      en: { translation: enTranslations },
      pt: { translation: ptTranslations }
    },
    lng: localStorage.getItem("stcsm_lang") || "en", /** English as default (or saved language) */
    fallbackLng: "en", /** Fallback to English if translation is missing */
    interpolation: {
      escapeValue: false /** React already safeguards from XSS */
    }
  });

export default i18n;
