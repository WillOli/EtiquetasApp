/** Mesmas classes que o CDN gerava: o Tailwind procura nomes no HTML e no JavaScript da interface. */
module.exports = {
  content: [
    '../../backend/src/main/resources/web/**/*.html',
    '../../backend/src/main/resources/web/**/*.js',
  ],
  theme: { extend: {} },
  plugins: [],
};
