/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./src/main/resources/templates/**/*.html",
    "./src/main/resources/templates/fragments/**/*.html",
    "./src/main/resources/static/**/*.html",
    "./src/main/resources/static/**/*.js",
    "./src/main/resources/static/frontend/**/*.html",
    "./src/main/resources/static/frontend/**/*.js",
  ],
  theme: {
    extend: {},
  },
  plugins: [],
};
