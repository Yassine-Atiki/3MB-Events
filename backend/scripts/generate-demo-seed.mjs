/**
 * Generates Flyway V2__seed_demo_data.sql from the FE mock dataset (ported).
 * Run: node scripts/generate-demo-seed.mjs
 */
import { writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { createHash } from 'node:crypto';

const __dirname = dirname(fileURLToPath(import.meta.url));
const OUT = join(__dirname, '../src/main/resources/db/migration/V2__seed_demo_data.sql');

/** Stable UUID from a logical key (mock string id / slug). */
function uuid(key) {
  const h = createHash('sha256').update(`3mb-demo:${key}`).digest();
  const b = Buffer.from(h.subarray(0, 16));
  b[6] = (b[6] & 0x0f) | 0x40;
  b[8] = (b[8] & 0x3f) | 0x80;
  const hex = b.toString('hex');
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

function sqlStr(v) {
  if (v === null || v === undefined) return 'NULL';
  return `'${String(v).replace(/'/g, "''")}'`;
}

function sqlTs(daysOffset, hour = 10) {
  // relative to migration apply time via SQL expression
  const sign = daysOffset >= 0 ? '+' : '';
  return `(TIMESTAMPTZ '2026-07-13T10:00:00Z' + INTERVAL '${sign}${daysOffset} days' + INTERVAL '${hour - 10} hours')`;
}

function sqlNowMinus(days, hour = 10) {
  return `(NOW() - INTERVAL '${days} days' + (INTERVAL '${hour} hours' - INTERVAL '10 hours'))`;
}

function sqlNowPlus(days, hour = 9) {
  return `(date_trunc('day', NOW()) + INTERVAL '${days} days' + INTERVAL '${hour} hours')`;
}

const PASSWORD_HASH = '$2a$10$DW8F.82m4F3gRsa6eZBrCuv1jX/C3egEjWuIYklI5Lm/UvPWPzRIG'; // Password123!

const COVER = [
  'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1591115765373-5207764f72e7?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1505373877841-8d25f7d46678?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1475721027785-f74eccf877e2?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1523580494863-6f3031224c94?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1556761175-5973dc0f32e7?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1552664730-d307ca884978?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1517048676732-d65bc937f952?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1508973379184-7517410fb0bc?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1531058020387-3be344556be6?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1543269865-cbf427effbad?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1594736797933-d0501ba2fe65?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1544531585-9847b68c8c86?auto=format&fit=crop&w=1200&q=80',
  'https://images.unsplash.com/photo-1587825140708-dfaf72ae4b04?auto=format&fit=crop&w=1200&q=80'
];

const GENERIC =
  "Rejoignez-nous pour une expérience enrichissante avec des intervenants de qualité, des sessions interactives et de nombreuses opportunités de networking. Places limitées, inscrivez-vous dès maintenant.";

function slugify(text) {
  return text
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/(^-|-$)/g, '');
}

const users = [
  { key: 'usr-participant', email: 'participant@3mb.com', first: 'Sara', last: 'El Amrani', role: 'PARTICIPANT', org: null, phone: '+212 6 12 34 56 78', avatar: 'https://i.pravatar.cc/150?u=participant@3mb.com', createdDays: 220, loginDays: 1 },
  { key: 'usr-organizer', email: 'organizer@3mb.com', first: 'Youssef', last: 'Bennani', role: 'ORGANIZER', org: 'EventCorp Maroc', phone: '+212 6 22 33 44 55', avatar: 'https://i.pravatar.cc/150?u=organizer@3mb.com', createdDays: 400, loginDays: 0 },
  { key: 'usr-organizer-2', email: 'organizer2@3mb.com', first: 'Fatima Zahra', last: 'Idrissi', role: 'ORGANIZER', org: 'Atlas Events', phone: '+212 6 44 55 66 77', avatar: 'https://i.pravatar.cc/150?u=organizer2@3mb.com', createdDays: 300, loginDays: 3 },
  { key: 'usr-admin', email: 'admin@3mb.com', first: 'Amine', last: 'Tazi', role: 'ADMIN', org: null, phone: '+212 6 99 88 77 66', avatar: 'https://i.pravatar.cc/150?u=admin@3mb.com', createdDays: 500, loginDays: 0 }
];

const categories = [
  { key: 'cat-conference', name: 'Conférence', slug: 'conference', icon: 'mic', description: 'Conférences et sommets professionnels' },
  { key: 'cat-formation', name: 'Formation', slug: 'formation', icon: 'graduation-cap', description: 'Formations et bootcamps' },
  { key: 'cat-atelier', name: 'Atelier', slug: 'atelier', icon: 'wrench', description: 'Ateliers pratiques et hands-on' },
  { key: 'cat-salon', name: 'Salon', slug: 'salon', icon: 'store', description: 'Salons et foires professionnelles' },
  { key: 'cat-soiree', name: 'Soirée', slug: 'soiree', icon: 'moon', description: 'Soirées, galas et concerts' },
  { key: 'cat-networking', name: 'Networking', slug: 'networking', icon: 'users', description: 'Rencontres et networking professionnel' },
  { key: 'cat-sport', name: 'Sport & Bien-être', slug: 'sport-bien-etre', icon: 'heart-pulse', description: 'Sport, santé et bien-être' }
];

const venues = [
  { key: 'venue-casa-palais', name: 'Palais des Congrès de Casablanca', address: "Route de l'Aéroport", city: 'Casablanca', postal: '20000', country: 'Maroc', lat: 33.5731, lng: -7.5898, capacity: 1200, description: 'Grand centre de congrès au cœur de Casablanca.' },
  { key: 'venue-casa-technopark', name: 'Technopark Casablanca', address: 'Route de Nouaceur', city: 'Casablanca', postal: '20250', country: 'Maroc', lat: 33.5228, lng: -7.6198, capacity: 300, description: "Hub d'innovation et d'entrepreneuriat." },
  { key: 'venue-rabat-villa-arts', name: 'Villa des Arts de Rabat', address: '10 Rue Beethoven', city: 'Rabat', postal: '10000', country: 'Maroc', lat: 34.0128, lng: -6.8319, capacity: 250, description: 'Espace culturel et artistique.' },
  { key: 'venue-rabat-sofitel', name: 'Sofitel Rabat Jardin des Roses', address: 'Souissi', city: 'Rabat', postal: '10100', country: 'Maroc', lat: 33.9878, lng: -6.8632, capacity: 500, description: 'Hôtel 5 étoiles avec salles de conférence.' },
  { key: 'venue-marrakech-palmeraie', name: 'Palmeraie Village Marrakech', address: 'Route de Fès', city: 'Marrakech', postal: '40000', country: 'Maroc', lat: 31.6849, lng: -7.9709, capacity: 800, description: 'Domaine évènementiel au cœur de la palmeraie.' },
  { key: 'venue-marrakech-palais-congres', name: 'Palais des Congrès Marrakech', address: 'Avenue Mohammed VI', city: 'Marrakech', postal: '40040', country: 'Maroc', lat: 31.6295, lng: -8.0089, capacity: 1500, description: 'Le plus grand centre de congrès du sud du Maroc.' },
  { key: 'venue-tanger-city-center', name: 'Tanger City Center', address: 'Avenue Mohammed VI', city: 'Tanger', postal: '90000', country: 'Maroc', lat: 35.7595, lng: -5.834, capacity: 400, description: 'Centre commercial et évènementiel moderne.' },
  { key: 'venue-fes-congress', name: 'Fès Congress Center', address: "Route d'Immouzer", city: 'Fès', postal: '30000', country: 'Maroc', lat: 34.0331, lng: -5.0003, capacity: 600, description: 'Centre de conférences au cœur de la ville impériale.' },
  { key: 'venue-agadir-founty', name: 'Founty Beach Resort', address: 'Secteur Founty', city: 'Agadir', postal: '80000', country: 'Maroc', lat: 30.4062, lng: -9.6303, capacity: 350, description: 'Resort en bord de mer pour évènements en plein air.' }
];

const O1 = 'usr-organizer';
const O2 = 'usr-organizer-2';

const eventSeeds = [
  { key: 'evt-ia', title: 'Conférence Intelligence Artificielle & Data 2026', short: "Les experts IA et data du Maroc se réunissent pour deux jours de conférences et démos.", cat: 'cat-conference', venue: 'venue-casa-palais', org: O1, city: 'Casablanca', startIn: 21, hour: 9, dur: 9, cap: 600, free: false, price: 450, created: 50 },
  { key: 'evt-salon-ent', title: "Salon de l'Entrepreneuriat Marocain", short: 'Le rendez-vous annuel des entrepreneurs, investisseurs et startups marocaines.', cat: 'cat-salon', venue: 'venue-casa-palais', org: O1, city: 'Casablanca', startIn: 35, hour: 10, dur: 8, cap: 1000, free: true, price: 0, created: 45 },
  { key: 'evt-mkt', title: 'Formation Marketing Digital Avancé', short: 'Formation intensive de 2 jours sur les stratégies marketing digital.', cat: 'cat-formation', venue: 'venue-casa-technopark', org: O2, city: 'Casablanca', startIn: 14, hour: 9, dur: 16, cap: 80, free: false, price: 1200, created: 30 },
  { key: 'evt-uxui', title: 'Atelier Design UX/UI pour Débutants', short: "Un atelier pratique pour apprendre les bases du design d'interface.", cat: 'cat-atelier', venue: 'venue-rabat-villa-arts', org: O2, city: 'Rabat', startIn: 10, hour: 14, dur: 6, cap: 40, free: false, price: 350, created: 20 },
  { key: 'evt-net-tech', title: 'Soirée Networking Tech & Startups', short: "Une soirée conviviale pour rencontrer l'écosystème tech casablancais.", cat: 'cat-networking', venue: 'venue-casa-technopark', org: O1, city: 'Casablanca', startIn: 7, hour: 19, dur: 3, cap: 150, free: true, price: 0, created: 15 },
  { key: 'evt-forum-emploi', title: 'Forum Emploi Jeunes Diplômés', short: 'Rencontrez des recruteurs et décrochez votre prochain emploi.', cat: 'cat-salon', venue: 'venue-rabat-sofitel', org: O2, city: 'Rabat', startIn: 28, hour: 9, dur: 7, cap: 500, free: true, price: 0, created: 40 },
  { key: 'evt-cyber', title: 'Conférence Cybersécurité au Maroc', short: 'Panorama des menaces et solutions de cybersécurité pour les entreprises marocaines.', cat: 'cat-conference', venue: 'venue-rabat-sofitel', org: O1, city: 'Rabat', startIn: 45, hour: 9, dur: 8, cap: 300, free: false, price: 600, created: 35 },
  { key: 'evt-bootcamp', title: 'Bootcamp Développement Web Full-Stack', short: 'Cinq jours intensifs pour maîtriser Angular, Node.js et les bases de données.', cat: 'cat-formation', venue: 'venue-casa-technopark', org: O1, city: 'Casablanca', startIn: 40, hour: 9, dur: 40, cap: 60, free: false, price: 3500, created: 60 },
  { key: 'evt-photo', title: 'Atelier Photographie Culinaire', short: 'Apprenez à sublimer vos plats en photo avec des professionnels.', cat: 'cat-atelier', venue: 'venue-marrakech-palmeraie', org: O2, city: 'Marrakech', startIn: 25, hour: 11, dur: 5, cap: 30, free: false, price: 400, created: 18 },
  { key: 'evt-gala', title: 'Gala de Charité "Cœurs Solidaires"', short: "Une soirée de gala au profit d'associations locales.", cat: 'cat-soiree', venue: 'venue-marrakech-palais-congres', org: O1, city: 'Marrakech', startIn: 60, hour: 20, dur: 5, cap: 400, free: false, price: 800, created: 55 },
  { key: 'evt-net-nord', title: 'Networking Afterwork Entrepreneurs du Nord', short: 'Rencontre informelle entre entrepreneurs de la région de Tanger.', cat: 'cat-networking', venue: 'venue-tanger-city-center', org: O2, city: 'Tanger', startIn: 12, hour: 18, dur: 3, cap: 120, free: true, price: 0, created: 10 },
  { key: 'evt-pme', title: 'Conférence Transformation Digitale des PME', short: 'Comment digitaliser son entreprise pour rester compétitif.', cat: 'cat-conference', venue: 'venue-fes-congress', org: O1, city: 'Fès', startIn: 50, hour: 9, dur: 7, cap: 250, free: false, price: 500, created: 42 },
  { key: 'evt-tourisme', title: 'Salon du Tourisme et Voyage', short: 'Découvrez les meilleures destinations et offres de voyage.', cat: 'cat-salon', venue: 'venue-agadir-founty', org: O2, city: 'Agadir', startIn: 33, hour: 10, dur: 8, cap: 350, free: true, price: 0, created: 28 },
  { key: 'evt-agile', title: 'Formation Gestion de Projet Agile & Scrum', short: 'Certification et bonnes pratiques Agile/Scrum pour chefs de projet.', cat: 'cat-formation', venue: 'venue-casa-palais', org: O1, city: 'Casablanca', startIn: 17, hour: 9, dur: 16, cap: 100, free: false, price: 2200, created: 22 },
  { key: 'evt-yoga', title: 'Atelier Yoga & Bien-être en Plein Air', short: "Une matinée de yoga et méditation face à l'océan.", cat: 'cat-sport', venue: 'venue-agadir-founty', org: O2, city: 'Agadir', startIn: 9, hour: 8, dur: 3, cap: 50, free: false, price: 150, created: 12 },
  { key: 'evt-jazz', title: 'Soirée Jazz sous les Étoiles', short: 'Concert de jazz en plein air dans un cadre exceptionnel.', cat: 'cat-soiree', venue: 'venue-marrakech-palmeraie', org: O1, city: 'Marrakech', startIn: 55, hour: 20, dur: 4, cap: 300, free: false, price: 300, created: 33 },
  { key: 'evt-femmes', title: 'Conférence Femmes Leaders du Maroc', short: "Un forum dédié au leadership féminin et à l'inclusion.", cat: 'cat-conference', venue: 'venue-rabat-villa-arts', org: O2, city: 'Rabat', startIn: 42, hour: 9, dur: 7, cap: 350, free: true, price: 0, created: 38 },
  { key: 'evt-hackathon', title: 'Hackathon National Innovation Verte', short: "48 heures pour créer des solutions technologiques pour l'environnement.", cat: 'cat-atelier', venue: 'venue-tanger-city-center', org: O1, city: 'Tanger', startIn: 65, hour: 9, dur: 48, cap: 150, free: true, price: 0, created: 48 },
  { key: 'evt-auto', title: "Salon de l'Auto Casablanca", short: 'Les dernières nouveautés automobiles exposées à Casablanca.', cat: 'cat-salon', venue: 'venue-casa-palais', org: O2, city: 'Casablanca', startIn: 70, hour: 10, dur: 9, cap: 1200, free: false, price: 100, created: 52 },
  { key: 'evt-js', title: 'Meetup Développeurs JavaScript Maroc', short: 'Rencontre mensuelle de la communauté JavaScript du Maroc.', cat: 'cat-networking', venue: 'venue-casa-technopark', org: O1, city: 'Casablanca', startIn: 5, hour: 18, dur: 3, cap: 100, free: true, price: 0, created: 8 },
  { key: 'evt-blockchain', title: 'Conférence Blockchain & Web3 Casablanca', short: "Retour sur l'édition passée dédiée à la blockchain et au web3.", cat: 'cat-conference', venue: 'venue-casa-palais', org: O1, city: 'Casablanca', startIn: -40, hour: 9, dur: 8, cap: 400, free: false, price: 500, created: 90 },
  { key: 'evt-excel', title: 'Formation Excel Avancé pour Managers', short: "Formation passée sur les fonctions avancées d'Excel.", cat: 'cat-formation', venue: 'venue-rabat-sofitel', org: O2, city: 'Rabat', startIn: -25, hour: 9, dur: 8, cap: 60, free: false, price: 900, created: 70 },
  { key: 'evt-digital-past', title: 'Salon Digital Marrakech Édition Passée', short: 'Salon dédié aux métiers du digital et de la tech.', cat: 'cat-salon', venue: 'venue-marrakech-palais-congres', org: O1, city: 'Marrakech', startIn: -60, hour: 9, dur: 7, cap: 700, free: true, price: 0, created: 110 },
  { key: 'evt-sante', title: 'Conférence Santé & Innovation Médicale', short: 'Innovations en santé au Maroc — édition en préparation.', cat: 'cat-conference', venue: 'venue-casa-palais', org: O1, city: 'Casablanca', startIn: 80, hour: 9, dur: 8, cap: 300, free: false, price: 550, created: 5, status: 'BROUILLON' },
  { key: 'evt-cuisine', title: 'Atelier Cuisine Marocaine Traditionnelle', short: 'Atelier culinaire authentique — en cours de révision.', cat: 'cat-atelier', venue: 'venue-fes-congress', org: O2, city: 'Fès', startIn: 30, hour: 11, dur: 4, cap: 25, free: false, price: 300, created: 6, status: 'EN_REVISION' },
  { key: 'evt-festival', title: 'Festival Musique Électronique Désert', short: 'Événement annulé suite à des contraintes logistiques.', cat: 'cat-soiree', venue: 'venue-marrakech-palmeraie', org: O1, city: 'Marrakech', startIn: 20, hour: 18, dur: 10, cap: 2000, free: false, price: 700, created: 65, status: 'ANNULE' }
];

const lines = [];
lines.push(`-- =============================================================================`);
lines.push(`-- 3MB Events — demo seed (ported from FE mock-data.ts)`);
lines.push(`-- Password for all demo users: Password123!`);
lines.push(`-- Idempotent: skips when admin@3mb.com already exists.`);
lines.push(`-- Generated by scripts/generate-demo-seed.mjs — do not edit by hand.`);
lines.push(`-- =============================================================================`);
lines.push(``);
lines.push(`DO $seed$`);
lines.push(`BEGIN`);
lines.push(`  IF EXISTS (SELECT 1 FROM users WHERE email = 'admin@3mb.com') THEN`);
lines.push(`    RAISE NOTICE 'Demo seed already applied — skipping V2 seed';`);
lines.push(`    RETURN;`);
lines.push(`  END IF;`);
lines.push(``);
lines.push(`  -- Remove lightweight leftovers from early DevDataSeeder (if any)`);
lines.push(`  DELETE FROM audit_log_entries;`);
lines.push(`  DELETE FROM refund_requests;`);
lines.push(`  DELETE FROM payment_intents;`);
lines.push(`  DELETE FROM tickets;`);
lines.push(`  DELETE FROM registrations;`);
lines.push(`  DELETE FROM ticket_types;`);
lines.push(`  DELETE FROM events;`);
lines.push(`  DELETE FROM venues;`);
lines.push(`  DELETE FROM categories;`);
lines.push(`  DELETE FROM password_reset_tokens;`);
lines.push(`  DELETE FROM refresh_tokens;`);
lines.push(`  DELETE FROM users;`);
lines.push(``);

// Users
lines.push(`  -- Users`);
for (const u of users) {
  lines.push(`  INSERT INTO users (id, email, password_hash, first_name, last_name, role, status, organization, phone, avatar_url, created_at, last_login_at)`);
  lines.push(`  VALUES (${sqlStr(uuid(u.key))}, ${sqlStr(u.email)}, ${sqlStr(PASSWORD_HASH)}, ${sqlStr(u.first)}, ${sqlStr(u.last)}, ${sqlStr(u.role)}, 'ACTIVE', ${sqlStr(u.org)}, ${sqlStr(u.phone)}, ${sqlStr(u.avatar)}, ${sqlNowMinus(u.createdDays)}, ${sqlNowMinus(u.loginDays)});`);
}
lines.push(``);

// Categories
lines.push(`  -- Categories`);
for (const c of categories) {
  lines.push(`  INSERT INTO categories (id, name, slug, icon, description)`);
  lines.push(`  VALUES (${sqlStr(uuid(c.key))}, ${sqlStr(c.name)}, ${sqlStr(c.slug)}, ${sqlStr(c.icon)}, ${sqlStr(c.description)});`);
}
lines.push(``);

// Venues
lines.push(`  -- Venues`);
for (const v of venues) {
  lines.push(`  INSERT INTO venues (id, name, address, city, postal_code, country, latitude, longitude, capacity, description)`);
  lines.push(`  VALUES (${sqlStr(uuid(v.key))}, ${sqlStr(v.name)}, ${sqlStr(v.address)}, ${sqlStr(v.city)}, ${sqlStr(v.postal)}, ${sqlStr(v.country)}, ${v.lat}, ${v.lng}, ${v.capacity}, ${sqlStr(v.description)});`);
}
lines.push(``);

// Events + ticket types
lines.push(`  -- Events + ticket types`);
eventSeeds.forEach((e, idx) => {
  const id = uuid(e.key);
  const slug = slugify(e.title);
  const status = e.status ?? 'PUBLIE';
  const cover = COVER[idx % COVER.length];
  const desc = `${e.short} ${GENERIC}`;
  const short = e.short.length > 255 ? e.short.slice(0, 252) + '...' : e.short;
  lines.push(`  INSERT INTO events (id, slug, title, description, short_description, cover_image_url, status, category_id, venue_id, organizer_id, start_at, end_at, city, capacity, visibility, price_from, is_free, created_at, updated_at)`);
  lines.push(`  VALUES (`);
  lines.push(`    ${sqlStr(id)}, ${sqlStr(slug)}, ${sqlStr(e.title)}, ${sqlStr(desc)}, ${sqlStr(short)}, ${sqlStr(cover)},`);
  lines.push(`    ${sqlStr(status)}, ${sqlStr(uuid(e.cat))}, ${sqlStr(uuid(e.venue))}, ${sqlStr(uuid(e.org))},`);
  lines.push(`    ${sqlNowPlus(e.startIn, e.hour)}, ${sqlNowPlus(e.startIn, e.hour)} + INTERVAL '${e.dur} hours',`);
  lines.push(`    ${sqlStr(e.city)}, ${e.cap}, 'PUBLIC', ${e.price.toFixed(2)}, ${e.free},`);
  lines.push(`    ${sqlNowMinus(e.created)}, ${sqlNowMinus(e.created)}`);
  lines.push(`  );`);

  if (e.free) {
    const tt = uuid(`${e.key}-tt-1`);
    const sold = Math.round(e.cap * 0.35);
    lines.push(`  INSERT INTO ticket_types (id, event_id, name, kind, price, currency, quantity_total, quantity_sold, sale_start_at, sale_end_at, max_per_order, description)`);
    lines.push(`  VALUES (${sqlStr(tt)}, ${sqlStr(id)}, 'Billet Gratuit', 'GRATUIT', 0.00, 'MAD', ${e.cap}, ${sold}, NULL, NULL, 6, ${sqlStr("Accès gratuit à l'événement.")});`);
  } else {
    const base = e.price || 200;
    const specs = [
      { k: 1, name: 'Standard', kind: 'STANDARD', price: base, tot: Math.round(e.cap * 0.6), soldRatio: 0.5, max: 5, d: "Accès standard à l'événement." },
      { k: 2, name: 'VIP', kind: 'VIP', price: Math.round(base * 2.2), tot: Math.round(e.cap * 0.15), soldRatio: 0.3, max: 4, d: 'Accès VIP avec avantages exclusifs.' },
      { k: 3, name: 'Early Bird', kind: 'EARLY_BIRD', price: Math.round(base * 0.7), tot: Math.round(e.cap * 0.25), soldRatio: 0.8, max: 3, d: 'Tarif réduit pour les premières inscriptions.' }
    ];
    for (const s of specs) {
      const tt = uuid(`${e.key}-tt-${s.k}`);
      const sold = Math.round(s.tot * s.soldRatio);
      lines.push(`  INSERT INTO ticket_types (id, event_id, name, kind, price, currency, quantity_total, quantity_sold, sale_start_at, sale_end_at, max_per_order, description)`);
      lines.push(`  VALUES (${sqlStr(tt)}, ${sqlStr(id)}, ${sqlStr(s.name)}, ${sqlStr(s.kind)}, ${s.price.toFixed(2)}, 'MAD', ${s.tot}, ${sold}, NULL, NULL, ${s.max}, ${sqlStr(s.d)});`);
    }
  }
  lines.push(``);
});

// Registrations referencing known event keys
const regs = [
  { key: 'reg-1', evt: 'evt-ia', user: 'usr-participant', tt: 'evt-ia-tt-1', status: 'CONFIRMED', qty: 1, price: 450, created: 12, checked: null },
  { key: 'reg-2', evt: 'evt-net-tech', user: 'usr-participant', tt: 'evt-net-tech-tt-1', status: 'CONFIRMED', qty: 1, price: 0, created: 4, checked: null },
  { key: 'reg-3', evt: 'evt-agile', user: 'usr-participant', tt: 'evt-agile-tt-3', status: 'PENDING', qty: 1, price: Math.round(2200 * 0.7), created: 1, checked: null },
  { key: 'reg-4', evt: 'evt-blockchain', user: 'usr-participant', tt: 'evt-blockchain-tt-1', status: 'ATTENDED', qty: 1, price: 500, created: 45, updated: 40, checked: 40 },
  { key: 'reg-5', evt: 'evt-photo', user: 'usr-participant', tt: 'evt-photo-tt-1', status: 'CANCELLED', qty: 1, price: 400, created: 8, updated: 2, checked: null },
  { key: 'reg-6', evt: 'evt-jazz', user: 'usr-participant', tt: 'evt-jazz-tt-2', status: 'REFUNDED', qty: 1, price: Math.round(300 * 2.2), created: 20, updated: 5, checked: null },
  { key: 'reg-7', evt: 'evt-auto', user: 'usr-participant', tt: 'evt-auto-tt-1', status: 'WAITLIST', qty: 1, price: 100, created: 2, checked: null },
  { key: 'reg-8', evt: 'evt-ia', user: 'usr-organizer-2', tt: 'evt-ia-tt-2', status: 'CONFIRMED', qty: 1, price: Math.round(450 * 2.2), created: 10, checked: null },
  { key: 'reg-9', evt: 'evt-net-tech', user: 'usr-admin', tt: 'evt-net-tech-tt-1', status: 'CONFIRMED', qty: 1, price: 0, created: 3, checked: null },
  { key: 'reg-10', evt: 'evt-gala', user: 'usr-organizer-2', tt: 'evt-gala-tt-1', status: 'CANCELLED', qty: 1, price: 800, created: 15, updated: 6, checked: null }
];

lines.push(`  -- Registrations`);
for (const r of regs) {
  const updated = r.updated ?? r.created;
  const checked = r.checked == null ? 'NULL' : sqlNowMinus(r.checked);
  lines.push(`  INSERT INTO registrations (id, event_id, user_id, ticket_type_id, status, quantity, total_price, currency, created_at, updated_at, checked_in_at)`);
  lines.push(`  VALUES (${sqlStr(uuid(r.key))}, ${sqlStr(uuid(r.evt))}, ${sqlStr(uuid(r.user))}, ${sqlStr(uuid(r.tt))}, ${sqlStr(r.status)}, ${r.qty}, ${r.price.toFixed(2)}, 'MAD', ${sqlNowMinus(r.created)}, ${sqlNowMinus(updated)}, ${checked});`);
}
lines.push(``);

const tickets = [
  { key: 'tkt-1', tt: 'evt-ia-tt-1', reg: 'reg-1', evt: 'evt-ia', owner: 'usr-participant', status: 'VALID', qr: 'QR-EVT-IA-REG1-1-A1B2C3', issued: 12 },
  { key: 'tkt-2', tt: 'evt-ia-tt-1', reg: 'reg-1', evt: 'evt-ia', owner: 'usr-participant', status: 'VALID', qr: 'QR-EVT-IA-REG1-2-D4E5F6', issued: 12 },
  { key: 'tkt-3', tt: 'evt-net-tech-tt-1', reg: 'reg-2', evt: 'evt-net-tech', owner: 'usr-participant', status: 'VALID', qr: 'QR-EVT-NET-REG2-1-G7H8I9', issued: 4 },
  { key: 'tkt-4', tt: 'evt-blockchain-tt-1', reg: 'reg-4', evt: 'evt-blockchain', owner: 'usr-participant', status: 'USED', qr: 'QR-EVT-BC-REG4-1-J1K2L3', issued: 45, used: 40 },
  { key: 'tkt-5', tt: 'evt-photo-tt-1', reg: 'reg-5', evt: 'evt-photo', owner: 'usr-participant', status: 'CANCELLED', qr: 'QR-EVT-PHOTO-REG5-1-M4N5O6', issued: 8 },
  { key: 'tkt-6', tt: 'evt-jazz-tt-2', reg: 'reg-6', evt: 'evt-jazz', owner: 'usr-participant', status: 'REFUNDED', qr: 'QR-EVT-JAZZ-REG6-1-P7Q8R9', issued: 20 },
  { key: 'tkt-7', tt: 'evt-ia-tt-2', reg: 'reg-8', evt: 'evt-ia', owner: 'usr-organizer-2', status: 'VALID', qr: 'QR-EVT-IA-REG8-1-S1T2U3', issued: 10 },
  { key: 'tkt-8', tt: 'evt-net-tech-tt-1', reg: 'reg-9', evt: 'evt-net-tech', owner: 'usr-admin', status: 'VALID', qr: 'QR-EVT-NET-REG9-1-V4W5X6', issued: 3 }
];

lines.push(`  -- Tickets`);
for (const t of tickets) {
  const used = t.used == null ? 'NULL' : sqlNowMinus(t.used);
  lines.push(`  INSERT INTO tickets (id, ticket_type_id, registration_id, event_id, owner_user_id, status, qr_code, seat_label, issued_at, used_at)`);
  lines.push(`  VALUES (${sqlStr(uuid(t.key))}, ${sqlStr(uuid(t.tt))}, ${sqlStr(uuid(t.reg))}, ${sqlStr(uuid(t.evt))}, ${sqlStr(uuid(t.owner))}, ${sqlStr(t.status)}, ${sqlStr(t.qr)}, NULL, ${sqlNowMinus(t.issued)}, ${used});`);
}
lines.push(``);

lines.push(`  -- Payment intents`);
lines.push(`  INSERT INTO payment_intents (id, registration_id, amount, currency, status, client_secret, created_at) VALUES`);
lines.push(`    (${sqlStr(uuid('pi-1'))}, ${sqlStr(uuid('reg-1'))}, 900.00, 'MAD', 'SUCCEEDED', 'mock_secret_pi-1', ${sqlNowMinus(12)}),`);
lines.push(`    (${sqlStr(uuid('pi-2'))}, ${sqlStr(uuid('reg-8'))}, 990.00, 'MAD', 'SUCCEEDED', 'mock_secret_pi-2', ${sqlNowMinus(10)});`);
lines.push(``);

lines.push(`  -- Refunds`);
lines.push(`  INSERT INTO refund_requests (id, registration_id, user_id, event_id, amount, currency, reason, status, requested_at, processed_at, admin_note) VALUES`);
lines.push(`    (${sqlStr(uuid('refund-1'))}, ${sqlStr(uuid('reg-6'))}, ${sqlStr(uuid('usr-participant'))}, ${sqlStr(uuid('evt-jazz'))}, 660.00, 'MAD', 'Empêchement de dernière minute.', 'PROCESSED', ${sqlNowMinus(6)}, ${sqlNowMinus(5)}, 'Remboursement traité suite à demande justifiée.'),`);
lines.push(`    (${sqlStr(uuid('refund-2'))}, ${sqlStr(uuid('reg-5'))}, ${sqlStr(uuid('usr-participant'))}, ${sqlStr(uuid('evt-photo'))}, 400.00, 'MAD', 'Conflit d''agenda.', 'REQUESTED', ${sqlNowMinus(2)}, NULL, NULL),`);
lines.push(`    (${sqlStr(uuid('refund-3'))}, ${sqlStr(uuid('reg-10'))}, ${sqlStr(uuid('usr-organizer-2'))}, ${sqlStr(uuid('evt-gala'))}, 800.00, 'MAD', 'Changement de programme.', 'REJECTED', ${sqlNowMinus(14)}, ${sqlNowMinus(12)}, 'Délai de remboursement dépassé.');`);
lines.push(``);

lines.push(`  -- Audit log`);
lines.push(`  INSERT INTO audit_log_entries (id, actor_user_id, actor_name, action, target_type, target_id, metadata, created_at) VALUES`);
lines.push(`    (${sqlStr(uuid('audit-1'))}, ${sqlStr(uuid('usr-admin'))}, 'Amine Tazi', 'USER_SUSPENDED', 'User', ${sqlStr(uuid('usr-organizer-2'))}, '{"reason":"Vérification de documents en attente."}'::jsonb, ${sqlNowMinus(60)}),`);
lines.push(`    (${sqlStr(uuid('audit-2'))}, ${sqlStr(uuid('usr-admin'))}, 'Amine Tazi', 'USER_REACTIVATED', 'User', ${sqlStr(uuid('usr-organizer-2'))}, NULL, ${sqlNowMinus(58)}),`);
lines.push(`    (${sqlStr(uuid('audit-3'))}, ${sqlStr(uuid('usr-organizer'))}, 'Youssef Bennani', 'EVENT_PUBLISHED', 'Event', ${sqlStr(uuid('evt-ia'))}, NULL, ${sqlNowMinus(50)}),`);
lines.push(`    (${sqlStr(uuid('audit-4'))}, ${sqlStr(uuid('usr-admin'))}, 'Amine Tazi', 'REFUND_PROCESSED', 'RefundRequest', ${sqlStr(uuid('refund-1'))}, NULL, ${sqlNowMinus(5)}),`);
lines.push(`    (${sqlStr(uuid('audit-5'))}, ${sqlStr(uuid('usr-admin'))}, 'Amine Tazi', 'REFUND_REJECTED', 'RefundRequest', ${sqlStr(uuid('refund-3'))}, NULL, ${sqlNowMinus(12)}),`);
lines.push(`    (${sqlStr(uuid('audit-6'))}, ${sqlStr(uuid('usr-organizer'))}, 'Youssef Bennani', 'EVENT_CANCELLED', 'Event', ${sqlStr(uuid('evt-festival'))}, '{"reason":"Contraintes logistiques."}'::jsonb, ${sqlNowMinus(3)});`);
lines.push(``);
lines.push(`  RAISE NOTICE 'Demo seed applied (admin@3mb.com / Password123!)';`);
lines.push(`END`);
lines.push(`$seed$;`);
lines.push(``);

writeFileSync(OUT, lines.join('\n'), 'utf8');
console.log(`Wrote ${OUT}`);
console.log('Demo logins (password Password123!):');
for (const u of users) console.log(`  ${u.email} (${u.role})`);
