export const environment = {
  production: true,
  /** Same-origin — nginx proxies /api/ to Spring (Docker / reverse proxy). */
  apiUrl: '/api',
  /** Backend geocode proxy (Photon / OSM, JWT required). */
  nominatimUrl: '/api/geocode',
  useMocks: false,
  /** Public Google OAuth Web client ID (safe in the browser). */
  googleClientId: '399163261650-pu4sckhdukim2hf61bv2qqa7md55eie8.apps.googleusercontent.com'
};
