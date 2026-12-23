#!/usr/bin/env node
/**
 * Zero-dependency documentation index builder, verifier, and token-saving CLI lookup
 * for OOSD-BonsaiCare.
 *
 * Commands:
 *   node docs/index/docs-index.mjs build
 *   node docs/index/docs-index.mjs check
 *   node docs/index/docs-index.mjs lookup <query...> [--max N] [--all]
 *   node docs/index/docs-index.mjs stats
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const SCRIPT_DIR = path.dirname(fileURLToPath(import.meta.url));
const REPO_ROOT = path.resolve(SCRIPT_DIR, '..', '..');
const INDEX_DIR = path.join(REPO_ROOT, 'docs', 'index');

const CORE_DOCS = [
  { rel: 'docs/SDD_BonsaiCare.md', role: 'SDD', priority: 1, title: 'SDD tổng hợp (Thiết kế mục tiêu)' },
  { rel: 'docs/SRS_BonsaiCare.md', role: 'SRS', priority: 2, title: 'SRS tổng hợp (D01)' },
  { rel: 'database.sql', role: 'DDL', priority: 3, type: 'sql', title: 'Lược đồ CSDL 13 bảng' },
  { rel: 'docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md', role: 'T08', priority: 4, title: 'T08 Review chéo, D1-D17, 15 câu bảo vệ' },
  { rel: 'README.md', role: 'README', priority: 5, title: 'README gốc dự án' },
];

const DETAIL_DOCS = [
  { rel: 'docs/requirements/T00_boi_canh_va_pham_vi.md', role: 'T00', priority: 8, title: 'T00 Bối cảnh & phạm vi (v2.4)' },
  { rel: 'docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md', role: 'T01', priority: 6, title: 'T01 Sản phẩm, Danh mục & EX-04' },
  { rel: 'docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md', role: 'T02', priority: 6, title: 'T02 Tồn kho, Bán hàng, Voucher & Thanh toán' },
  { rel: 'docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md', role: 'T03', priority: 6, title: 'T03 Tài khoản, Phân quyền, Tra cứu đơn & NFR' },
  { rel: 'docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md', role: 'T04', priority: 7, title: 'T04 Use Case, Analysis Class, Seq SP & Catalog' },
  { rel: 'docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md', role: 'T05', priority: 7, title: 'T05 State, Seq Checkout, Decorator & Strategy' },
  { rel: 'docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md', role: 'T06', priority: 7, title: 'T06 Component, Seq Auth/Order & Salespoint' },
  { rel: 'docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md', role: 'T07', priority: 7, title: 'T07 Design Class Diagram & Quyết định TK' },
  { rel: 'docs/project/do_an_quan_ly_ban_hang_salespoint.md', role: 'SPEC', priority: 9, title: 'Đề bài kết thúc học phần' },
  { rel: 'docs/project/ke_hoach_giai_doan_dau.md', role: 'PLAN', priority: 9, title: 'Kế hoạch giai đoạn đầu T00-T08' },
  { rel: 'docs/README.md', role: 'NAV', priority: 10, title: 'Mục lục thư mục docs/' },
  { rel: 'docs/uml/README.md', role: 'NAV', priority: 10, title: 'Danh mục sơ đồ UML' },
  { rel: 'docs/uml/architecture/README.md', role: 'NAV', priority: 10, title: '5 sơ đồ kiến trúc & thiết kế' },
  { rel: 'docs/design/README.md', role: 'NAV', priority: 10, title: 'Quy ước thiết kế UI/UX desktop' },
];

const ALL_DOCS = [...CORE_DOCS, ...DETAIL_DOCS];

const ROLE_BY_REL = new Map(ALL_DOCS.map((d) => [d.rel, d.role]));
const PRIORITY_BY_REL = new Map(ALL_DOCS.map((d) => [d.rel, d.priority]));

const SDD_REL = 'docs/SDD_BonsaiCare.md';
const SRS_REL = 'docs/SRS_BonsaiCare.md';
const DDL_REL = 'database.sql';
const T00_REL = 'docs/requirements/T00_boi_canh_va_pham_vi.md';
const T01_REL = 'docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md';
const T02_REL = 'docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md';
const T03_REL = 'docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md';
const T04_REL = 'docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md';
const T05_REL = 'docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md';
const T06_REL = 'docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md';
const T07_REL = 'docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md';
const T08_REL = 'docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md';

const REQUIRED_UI_TEMPLATES = {
  '00-tai-lieu-thiet-ke': 'fragments/layout.html, static/css/style.css',
  '01-trang-chu': 'index.html',
  '02-dang-nhap': 'auth/login.html',
  '03-dang-ky': 'auth/register.html',
  '04-danh-muc-san-pham': 'catalog/list.html',
  '05-chi-tiet-san-pham': 'catalog/detail.html',
  '06-gio-hang-khach-hang': 'cart/index.html (CUSTOMER)',
  '07-danh-muc-tai-quay': 'catalog/list.html (STAFF)',
  '08-chi-tiet-san-pham-tai-quay': 'catalog/detail.html (STAFF)',
  '09-gio-hang-tai-quay': 'cart/index.html (STAFF)',
  '10-don-hang-cua-toi': 'order/list.html (CUSTOMER)',
  '11-chi-tiet-don-khach-hang': 'order/detail.html (CUSTOMER)',
  '12-don-hang-nhan-vien': 'order/list.html (STAFF)',
  '13-chi-tiet-don-tai-quay': 'order/detail.html (STAFF)',
  '14-trang-chu-kiem-nhiem': 'index.html (MANAGER+STAFF)',
  '15-quan-ly-san-pham': 'catalog/manage.html',
  '16-chi-tiet-san-pham-quan-ly': 'catalog/detail.html (MANAGER)',
  '17-them-san-pham': 'catalog/form.html (new)',
  '18-chinh-sua-san-pham': 'catalog/form.html (edit)',
  '19-ton-kho': 'inventory/list.html',
  '20-nhap-hang': 'inventory/restock.html',
  '21-lich-su-phieu-nhap': 'inventory/receipts.html',
  '22-chi-tiet-phieu-nhap': 'inventory/receipts.html (detail)',
  '23-quan-ly-khuyen-mai': 'voucher/list.html',
  '24-tao-voucher': 'voucher/form.html (new)',
  '25-chinh-sua-voucher': 'voucher/form.html (edit)',
  '26-don-hang-toan-cua-hang': 'order/list.html (MANAGER)',
  '27-chi-tiet-don-quan-ly': 'order/detail.html (MANAGER)',
  '28-loi-403': 'error/403.html',
  '29-loi-404': 'error/404.html',
  '30-loi-500': 'error/500.html',
};

const GENERATED_NOTICE = '<!-- Tự sinh bởi docs/index/docs-index.mjs — không sửa tay. Chạy `node docs/index/docs-index.mjs build` sau khi cập nhật tài liệu. -->';

// ---------- Utilities ----------

function toPosix(p) {
  return p.split(path.sep).join('/');
}

function readUtf8(rel) {
  return fs.readFileSync(path.join(REPO_ROOT, rel), 'utf8');
}

function splitLines(raw) {
  // Match read_file line numbering exactly (strip only one trailing newline)
  if (!raw) return [];
  return raw.replace(/\r?\n$/, '').split(/\r?\n/);
}

function estTokens(bytes) {
  return Math.max(1, Math.ceil(bytes / 3.2));
}

function fmtKb(bytes) {
  return `${(bytes / 1024).toFixed(1)} KB`;
}

function fmtTok(tokens) {
  if (tokens >= 1000) return `${(tokens / 1000).toFixed(1)}k`;
  return String(tokens);
}

function foldVi(str) {
  return String(str || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[đĐ]/g, 'd')
    .toLowerCase();
}

function stripMd(str) {
  return String(str || '')
    .replace(/\[([^\]]+)\]\([^)]+\)/g, '$1')
    .replace(/<br\s*\/?>/gi, ' ')
    .replace(/<[^>]+>/g, '')
    .replace(/\*\*/g, '')
    .replace(/`/g, '')
    .replace(/\*/g, '')
    .replace(/\\\|/g, '|')
    .replace(/\s+/g, ' ')
    .trim();
}

function truncate(str, max = 72) {
  const s = stripMd(str);
  if (s.length <= max) return s;
  return `${s.slice(0, max - 1).trimEnd()}…`;
}

function escCell(str) {
  return String(str ?? '').replace(/\|/g, '\\|').replace(/\r?\n/g, ' ').trim();
}

function relLinkFromIndex(relPath) {
  return `../../${relPath}`;
}

function fmtRange(s, e) {
  return s === e ? `L${s}` : `L${s}-${e}`;
}

function fmtRef(rel, s, e) {
  return `${rel}:${fmtRange(s, e)}`;
}

function mdRef(rel, s, e, label) {
  const lbl = label || `${path.basename(rel)}:${fmtRange(s, e)}`;
  return `[${lbl}](${relLinkFromIndex(rel)}#L${s})`;
}

function sliceBytes(lines, startLine, endLine) {
  let bytes = 0;
  for (let i = startLine - 1; i < endLine && i < lines.length; i++) {
    bytes += Buffer.byteLength(lines[i], 'utf8') + 1;
  }
  return bytes;
}

function splitTableCells(line) {
  const trimmed = line.trim();
  if (!trimmed.startsWith('|')) return [];
  const inner = trimmed.replace(/^\|/, '').replace(/\|$/, '');
  return inner.split(/(?<!\\)\|/).map((c) => c.trim());
}

// ---------- Parsers ----------

function parseMarkdown(meta) {
  const raw = readUtf8(meta.rel);
  const bytes = Buffer.byteLength(raw, 'utf8');
  const lines = splitLines(raw);
  const sections = [];
  const umlBlocks = [];

  let inFence = false;
  let fenceChar = '';
  let fenceLen = 0;
  let fenceLang = '';
  let fenceStart = 0;
  let pendingAnchor = null;
  let pendingAnchorLine = -100;
  let lastAnchorBeforeFence = null;

  for (let i = 0; i < lines.length; i++) {
    const lineNum = i + 1;
    const line = lines[i];

    const fenceMatch = line.match(/^\s*(`{3,}|~{3,})(.*)$/);
    if (fenceMatch) {
      const marker = fenceMatch[1];
      const rest = fenceMatch[2].trim();
      if (!inFence) {
        inFence = true;
        fenceChar = marker[0];
        fenceLen = marker.length;
        fenceLang = rest.toLowerCase();
        fenceStart = lineNum;
        lastAnchorBeforeFence = (lineNum - pendingAnchorLine <= 4) ? pendingAnchor : null;
        continue;
      } else if (marker[0] === fenceChar && marker.length >= fenceLen && rest === '') {
        if (fenceLang.startsWith('plantuml')) {
          let title = '';
          for (let k = fenceStart; k < i; k++) {
            const tm = lines[k].match(/^\s*title\s+(.+)$/);
            if (tm) { title = tm[1].trim(); break; }
          }
          umlBlocks.push({
            file: meta.rel,
            anchor: lastAnchorBeforeFence || '',
            title,
            startLine: fenceStart,
            endLine: lineNum,
            bytes: sliceBytes(lines, fenceStart, lineNum),
            tokens: estTokens(sliceBytes(lines, fenceStart, lineNum)),
          });
        }
        inFence = false;
        fenceChar = '';
        fenceLen = 0;
        fenceLang = '';
        lastAnchorBeforeFence = null;
        continue;
      }
    }

    if (inFence) continue;

    const anchorMatch = line.match(/<a\s+id="([^"]+)"\s*><\/a>/i);
    if (anchorMatch) {
      pendingAnchor = anchorMatch[1];
      pendingAnchorLine = lineNum;
      continue;
    }

    const headingMatch = line.match(/^(#{1,4})\s+(.+)$/);
    if (headingMatch) {
      const level = headingMatch[1].length;
      const rawTitle = headingMatch[2].trim();
      const title = stripMd(rawTitle);
      const anchor = (lineNum - pendingAnchorLine <= 3) ? pendingAnchor : '';
      pendingAnchor = null;
      pendingAnchorLine = -100;
      sections.push({
        file: meta.rel,
        role: meta.role,
        level,
        title,
        rawTitle,
        anchor,
        startLine: lineNum,
        endLine: lines.length,
        bytes: 0,
        tokens: 0,
      });
    }
  }

  // Close section ranges: end at next heading of level <= current
  for (let i = 0; i < sections.length; i++) {
    const cur = sections[i];
    let endLine = lines.length;
    for (let j = i + 1; j < sections.length; j++) {
      if (sections[j].level <= cur.level) {
        endLine = sections[j].startLine - 1;
        break;
      }
    }
    cur.endLine = Math.max(cur.startLine, endLine);
    cur.bytes = sliceBytes(lines, cur.startLine, cur.endLine);
    cur.tokens = estTokens(cur.bytes);
  }

  return {
    ...meta,
    bytes,
    lineCount: lines.length,
    tokens: estTokens(bytes),
    lines,
    sections,
    umlBlocks,
  };
}

function parseSql(meta) {
  const raw = readUtf8(meta.rel);
  const bytes = Buffer.byteLength(raw, 'utf8');
  const lines = splitLines(raw);
  const tables = [];
  const sections = [];

  for (let i = 0; i < lines.length; i++) {
    const createMatch = lines[i].match(/^CREATE\s+TABLE\s+([A-Z0-9_]+)\s*\(/i);
    if (!createMatch) continue;
    const name = createMatch[1].toUpperCase();
    let startLine = i + 1;
    let desc = '';
    if (i >= 2 && /^--\s*\d+\.\s+/.test(lines[i - 2])) {
      startLine = i - 1;
      const dm = lines[i - 2].match(/^--\s*(\d+)\.\s+[A-Z0-9_]+\s*(?:\((.+)\))?/i);
      if (dm && dm[2]) desc = dm[2].trim();
    } else if (i >= 1 && /^--\s*\d+\.\s+/.test(lines[i - 1])) {
      startLine = i;
    }
    let endLine = lines.length;
    for (let j = i + 1; j < lines.length; j++) {
      if (/^\);\s*$/.test(lines[j])) {
        endLine = j + 1;
        break;
      }
    }
    const secBytes = sliceBytes(lines, startLine, endLine);
    tables.push({
      index: tables.length + 1,
      name,
      desc,
      file: meta.rel,
      startLine,
      endLine,
      bytes: secBytes,
      tokens: estTokens(secBytes),
    });
    sections.push({
      file: meta.rel,
      role: meta.role,
      level: 2,
      title: `${tables.length}. ${name}${desc ? ` (${desc})` : ''}`,
      rawTitle: name,
      anchor: '',
      startLine,
      endLine,
      bytes: secBytes,
      tokens: estTokens(secBytes),
    });
  }

  return {
    ...meta,
    bytes,
    lineCount: lines.length,
    tokens: estTokens(bytes),
    lines,
    sections,
    tables,
    umlBlocks: [],
  };
}

function listFilesRecursive(dir, extFilter) {
  const out = [];
  if (!fs.existsSync(dir)) return out;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      out.push(...listFilesRecursive(full, extFilter));
    } else if (!extFilter || extFilter(entry.name)) {
      out.push(full);
    }
  }
  return out;
}

function parsePumlFiles() {
  const pumlPaths = listFilesRecursive(path.join(REPO_ROOT, 'docs', 'uml'), (n) => n.endsWith('.puml'))
    .map((f) => toPosix(path.relative(REPO_ROOT, f)))
    .sort();

  const pumlFiles = [];
  const types = [];

  for (const rel of pumlPaths) {
    const raw = readUtf8(rel);
    const bytes = Buffer.byteLength(raw, 'utf8');
    const lines = splitLines(raw);
    let title = '';
    for (const l of lines) {
      const m = l.match(/^\s*title\s+(.+)$/);
      if (m) { title = m[1].trim(); break; }
    }
    const group = rel.includes('/architecture/') ? 'architecture' : rel.includes('/srs/') ? 'srs' : 'entity';
    pumlFiles.push({
      rel,
      name: path.basename(rel, '.puml'),
      group,
      title,
      bytes,
      lineCount: lines.length,
      tokens: estTokens(bytes),
    });

    if (rel === 'docs/uml/architecture/class.puml' || rel === 'docs/uml/entity_class_diagram.puml') {
      for (let i = 0; i < lines.length; i++) {
        const tm = lines[i].match(/^\s*(?:abstract\s+)?(class|interface|enum)\s+([A-Za-z_][A-Za-z0-9_]*)\b(.*)$/);
        if (!tm) continue;
        const kind = tm[1];
        const name = tm[2];
        let endLine = i + 1;
        if (tm[3].includes('{')) {
          let depth = (tm[3].match(/\{/g) || []).length - (tm[3].match(/\}/g) || []).length;
          for (let j = i + 1; j < lines.length && depth > 0; j++) {
            depth += (lines[j].match(/\{/g) || []).length - (lines[j].match(/\}/g) || []).length;
            endLine = j + 1;
          }
        }
        types.push({
          name,
          kind,
          file: rel,
          startLine: i + 1,
          endLine,
          tokens: estTokens(sliceBytes(lines, i + 1, endLine)),
        });
      }
    }
  }

  return { pumlFiles, types };
}

function parseDesignScreens() {
  const designDir = path.join(REPO_ROOT, 'docs', 'design');
  if (!fs.existsSync(designDir)) return [];
  const dirs = fs.readdirSync(designDir, { withFileTypes: true })
    .filter((d) => d.isDirectory() && /^\d{2}-/.test(d.name))
    .map((d) => d.name)
    .sort();

  return dirs.map((dir) => {
    const pngs = fs.readdirSync(path.join(designDir, dir))
      .filter((f) => f.endsWith('.png'))
      .sort();
    const frameIds = pngs.map((f) => {
      const m = f.match(/^(\d{2}\.\d{2})-(.+)\.png$/);
      return m ? `${m[1]}` : f.replace(/\.png$/, '');
    });
    const labels = pngs.map((f) => f.replace(/\.png$/, ''));
    return {
      dir,
      rel: `docs/design/${dir}`,
      count: pngs.length,
      frameIds,
      labels,
      template: REQUIRED_UI_TEMPLATES[dir] || '',
    };
  });
}

// ---------- Section & Table Helpers ----------

function findSection(doc, pred) {
  return doc.sections.find(pred) || null;
}

function mustSection(doc, pred, desc) {
  const s = findSection(doc, pred);
  if (!s) throw new Error(`Missing expected section in ${doc.rel}: ${desc}`);
  return s;
}

function extractTableRows(lines, startLine, endLine) {
  const rows = [];
  for (let i = startLine - 1; i < Math.min(endLine, lines.length); i++) {
    const line = lines[i];
    if (!line.trim().startsWith('|')) continue;
    const cells = splitTableCells(line);
    if (cells.length === 0) continue;
    // Skip separator rows
    if (cells.every((c) => /^:?-{2,}:?$/.test(c))) continue;
    rows.push({ line: i + 1, cells });
  }
  return rows;
}

function extractRoutes(sddDoc) {
  const routes = [];
  const sec51 = mustSection(sddDoc, (s) => s.level === 3 && s.title.includes('5.1.'), 'SDD 5.1');
  const controllerSecs = sddDoc.sections.filter(
    (s) => s.level === 4 && s.startLine > sec51.startLine && s.startLine <= sec51.endLine && /^\d+\.\s+/.test(s.title)
  );
  for (const cs of controllerSecs) {
    const cm = cs.title.match(/^\d+\.\s+([A-Za-z]+Controller)/);
    const controller = cm ? cm[1] : cs.title;
    const rows = extractTableRows(sddDoc.lines, cs.startLine, cs.endLine);
    for (const r of rows) {
      const rawCell = r.cells[0].replace(/`/g, '').trim();
      const m = rawCell.match(/^(GET|POST|PUT|DELETE|PATCH)?\s*(\/\S*)/i);
      if (!m) continue;
      const method = (m[1] || 'ANY').toUpperCase();
      const url = m[2];
      const role = stripMd(r.cells[1] || '');
      const status = stripMd(r.cells[4] || '');
      const view = stripMd(r.cells[5] || '');
      routes.push({
        controller,
        controllerSection: { startLine: cs.startLine, endLine: cs.endLine },
        method,
        url,
        role,
        status,
        view: truncate(view, 80),
        file: sddDoc.rel,
        startLine: r.line,
        endLine: r.line,
      });
    }
  }
  return { controllerSections: controllerSecs, routes };
}

function extractIds(docsByRel) {
  const srs = docsByRel.get(SRS_REL);
  const sdd = docsByRel.get(SDD_REL);
  const t00 = docsByRel.get(T00_REL);
  const t01 = docsByRel.get(T01_REL);
  const t02 = docsByRel.get(T02_REL);
  const t03 = docsByRel.get(T03_REL);
  const t08 = docsByRel.get(T08_REL);

  const ids = [];
  const addId = (item) => ids.push(item);

  // Actors (ACT-01..03)
  const srs21 = mustSection(srs, (s) => s.title.startsWith('2.1.'), 'SRS 2.1');
  const t00Sec2 = mustSection(t00, (s) => s.level === 2 && s.title.startsWith('2.'), 'T00 2.');
  const t00Actors = new Map();
  for (const r of extractTableRows(t00.lines, t00Sec2.startLine, t00Sec2.endLine)) {
    const id = stripMd(r.cells[0]);
    if (/^ACT-\d{2}$/.test(id)) t00Actors.set(id, { file: T00_REL, startLine: r.line, endLine: r.line });
  }
  for (const r of extractTableRows(srs.lines, srs21.startLine, srs21.endLine)) {
    const id = stripMd(r.cells[0]);
    if (/^ACT-\d{2}$/.test(id)) {
      const det = t00Actors.get(id);
      addId({
        id,
        group: 'ACT',
        summary: truncate(`${stripMd(r.cells[1])}: ${stripMd(r.cells[2])}`, 72),
        primary: { file: SRS_REL, startLine: r.line, endLine: r.line },
        detail: det ? [det] : [],
      });
    }
  }

  // Assumptions (A-01..12)
  const srs23 = mustSection(srs, (s) => s.title.startsWith('2.3.'), 'SRS 2.3');
  const t00Sec41 = mustSection(t00, (s) => s.title.startsWith('4.1.'), 'T00 4.1');
  const t00Assump = new Map();
  for (const r of extractTableRows(t00.lines, t00Sec41.startLine, t00Sec41.endLine)) {
    const id = stripMd(r.cells[0]);
    if (/^A-\d{2}$/.test(id)) t00Assump.set(id, { file: T00_REL, startLine: r.line, endLine: r.line });
  }
  for (const r of extractTableRows(srs.lines, srs23.startLine, srs23.endLine)) {
    const id = stripMd(r.cells[0]);
    if (/^A-\d{2}$/.test(id)) {
      const det = t00Assump.get(id);
      addId({
        id,
        group: 'A',
        summary: truncate(r.cells[1], 72),
        primary: { file: SRS_REL, startLine: r.line, endLine: r.line },
        detail: det ? [det] : [],
      });
    }
  }

  // FR-01..12 & EX-04, EX-05 from SRS 3.1..3.5 (grouped + sub-IDs)
  const frDetailMap = {
    'FR-01': findSection(t03, (s) => s.title.startsWith('3.1.')),
    'FR-02': findSection(t03, (s) => s.title.startsWith('3.2.')),
    'FR-03': findSection(t01, (s) => s.title.startsWith('3.1.')),
    'FR-04': findSection(t01, (s) => s.title.startsWith('3.2.')),
    'FR-05': findSection(t02, (s) => s.title.startsWith('3.1.')),
    'FR-06': findSection(t02, (s) => s.title.startsWith('3.2.')),
    'FR-07': findSection(t02, (s) => s.title.startsWith('3.3.')),
    'FR-08': findSection(t02, (s) => s.title.startsWith('3.4.')),
    'FR-09': findSection(t02, (s) => s.title.startsWith('3.6.')),
    'FR-10': findSection(t02, (s) => s.title.startsWith('3.7.')),
    'FR-11': findSection(t02, (s) => s.title.startsWith('3.8.')),
    'FR-12': findSection(t03, (s) => s.title.startsWith('3.3.')),
    'EX-04': findSection(t01, (s) => s.title.startsWith('3.3.')),
    'EX-05': findSection(t02, (s) => s.title.startsWith('3.5.')),
  };
  const srs3 = mustSection(srs, (s) => s.level === 2 && s.title.startsWith('3.'), 'SRS 3.');
  const frGroups = new Map();
  for (const r of extractTableRows(srs.lines, srs3.startLine, srs3.endLine)) {
    const rawId = stripMd(r.cells[0]);
    const m = rawId.match(/^((?:FR|EX)-\d{2})\.(\d+)$/);
    if (!m) continue;
    const parent = m[1];
    const desc = stripMd(r.cells[1] || '');
    if (!frGroups.has(parent)) {
      frGroups.set(parent, { startLine: r.line, endLine: r.line, firstDesc: desc, subs: [] });
    }
    const g = frGroups.get(parent);
    g.endLine = r.line;
    g.subs.push({ id: rawId, line: r.line, desc: truncate(desc, 72) });
  }
  for (const [parent, g] of frGroups.entries()) {
    const det = frDetailMap[parent];
    addId({
      id: parent,
      group: parent.startsWith('EX') ? 'EX' : 'FR',
      summary: truncate(g.firstDesc, 68),
      primary: { file: SRS_REL, startLine: g.startLine, endLine: g.endLine },
      detail: det ? [{ file: det.file, startLine: det.startLine, endLine: det.endLine }] : [],
      subIds: g.subs.map((x) => x.id),
    });
    for (const sub of g.subs) {
      addId({
        id: sub.id,
        group: 'FR_SUB',
        summary: sub.desc,
        primary: { file: SRS_REL, startLine: sub.line, endLine: sub.line },
        detail: det ? [{ file: det.file, startLine: det.startLine, endLine: det.endLine }] : [],
      });
    }
  }

  // Use Cases (UC-*)
  const ucDetailMap = {
    'UC-AUT-01': findSection(t03, (s) => s.level === 3 && s.title.includes('UC-AUT-01')),
    'UC-AUT-02': findSection(t03, (s) => s.level === 3 && s.title.includes('UC-AUT-02')),
    'UC-PRD-01': findSection(t01, (s) => s.level === 3 && s.title.includes('UC-PRD-01')),
    'UC-PRD-02': findSection(t01, (s) => s.level === 3 && s.title.includes('UC-PRD-02')),
    'UC-INV-01': findSection(t02, (s) => s.level === 3 && s.title.includes('UC-INV-01')),
    'UC-VCH-01': findSection(t02, (s) => s.level === 3 && s.title.startsWith('3.5.')) || findSection(t02, (s) => s.level === 4 && s.title.includes('EX-05.A')),
    'UC-SAL-01': findSection(t02, (s) => s.level === 3 && s.title.includes('UC-SAL-01')),
    'UC-ORD-01': findSection(t03, (s) => s.level === 3 && s.title.includes('UC-ORD-01')),
  };
  for (const s of srs.sections) {
    if (s.level !== 3) continue;
    const m = s.title.match(/^\d+\.\d+\.\s+(UC-[A-Z]{3}-\d{2})\s*[—–-]\s*(.+)$/);
    if (!m) continue;
    const id = m[1];
    const det = ucDetailMap[id];
    addId({
      id,
      group: 'UC',
      summary: truncate(m[2].split('·')[0], 68),
      primary: { file: SRS_REL, startLine: s.startLine, endLine: s.endLine },
      detail: det ? [{ file: det.file, startLine: det.startLine, endLine: det.endLine }] : [],
    });
  }

  // BR-01..10
  const srs36 = mustSection(srs, (s) => s.title.startsWith('3.6.'), 'SRS 3.6');
  const t02Sec41 = mustSection(t02, (s) => s.level === 3 && s.title.startsWith('4.1.'), 'T02 4.1');
  const t03Sec41 = mustSection(t03, (s) => s.level === 3 && s.title.startsWith('4.1.'), 'T03 4.1');
  const t02Br = new Map();
  for (const r of extractTableRows(t02.lines, t02Sec41.startLine, t02Sec41.endLine)) {
    const id = stripMd(r.cells[0]).match(/\b(BR-\d{2})\b/)?.[1];
    if (id) t02Br.set(id, { file: T02_REL, startLine: r.line, endLine: r.line });
  }
  for (const r of extractTableRows(srs.lines, srs36.startLine, srs36.endLine)) {
    const id = stripMd(r.cells[0]);
    if (!/^BR-\d{2}$/.test(id)) continue;
    const det = [];
    if (t02Br.has(id)) det.push(t02Br.get(id));
    if (id === 'BR-09') det.push({ file: T03_REL, startLine: t03Sec41.startLine, endLine: t03Sec41.endLine });
    addId({
      id,
      group: 'BR',
      summary: truncate(r.cells[1], 72),
      primary: { file: SRS_REL, startLine: r.line, endLine: r.line },
      detail: det,
    });
  }

  // BR-PRD-01..08 and EX04-BR01..05 (T01 §4)
  const t01Sec4 = mustSection(t01, (s) => s.level === 2 && s.title.startsWith('4.'), 'T01 4.');
  for (const r of extractTableRows(t01.lines, t01Sec4.startLine, t01Sec4.endLine)) {
    const id = stripMd(r.cells[0]).match(/^(BR-PRD-\d{2}|EX04-BR\d{2})$/)?.[1];
    if (!id) continue;
    addId({
      id,
      group: id.startsWith('BR-PRD') ? 'BR-PRD' : 'EX04-BR',
      summary: truncate(r.cells[1], 68),
      primary: { file: T01_REL, startLine: r.line, endLine: r.line },
      detail: [],
    });
  }

  // EX05-BR01..08 and PAY-BR01..06 (T02 §4.2, §4.5)
  const t02Sec42 = mustSection(t02, (s) => s.level === 3 && s.title.startsWith('4.2.'), 'T02 4.2');
  const t02Sec45 = mustSection(t02, (s) => s.level === 3 && s.title.startsWith('4.5.'), 'T02 4.5');
  for (const r of extractTableRows(t02.lines, t02Sec42.startLine, t02Sec42.endLine)) {
    const id = stripMd(r.cells[0]).match(/^(EX05-BR\d{2})$/)?.[1];
    if (!id) continue;
    addId({
      id,
      group: 'EX05-BR',
      summary: truncate(r.cells[1], 68),
      primary: { file: T02_REL, startLine: r.line, endLine: r.line },
      detail: [],
    });
  }
  for (const r of extractTableRows(t02.lines, t02Sec45.startLine, t02Sec45.endLine)) {
    const id = stripMd(r.cells[0]).match(/^(PAY-BR\d{2})$/)?.[1];
    if (!id) continue;
    addId({
      id,
      group: 'PAY-BR',
      summary: truncate(r.cells[1], 68),
      primary: { file: T02_REL, startLine: r.line, endLine: r.line },
      detail: [],
    });
  }

  // NFR-01..07
  const srs5 = mustSection(srs, (s) => s.level === 2 && s.title.startsWith('5.'), 'SRS 5.');
  const t03Sec5 = mustSection(t03, (s) => s.level === 2 && s.title.startsWith('5.'), 'T03 5.');
  const t03Nfr = new Map();
  for (const r of extractTableRows(t03.lines, t03Sec5.startLine, t03Sec5.endLine)) {
    const id = stripMd(r.cells[0]).match(/^(NFR-\d{2})$/)?.[1];
    if (id) t03Nfr.set(id, { file: T03_REL, startLine: r.line, endLine: r.line, label: stripMd(r.cells[1] || '') });
  }
  for (const r of extractTableRows(srs.lines, srs5.startLine, srs5.endLine)) {
    const id = stripMd(r.cells[0]);
    if (!/^NFR-\d{2}$/.test(id)) continue;
    const det = t03Nfr.get(id);
    addId({
      id,
      group: 'NFR',
      summary: truncate(det?.label || r.cells[1], 68),
      primary: { file: SRS_REL, startLine: r.line, endLine: r.line },
      detail: det ? [{ file: det.file, startLine: det.startLine, endLine: det.endLine }] : [],
    });
  }

  // D1..D17 ONLY inside T08 §2.3
  const t08Sec23 = mustSection(t08, (s) => s.level === 3 && s.title.startsWith('2.3.'), 'T08 2.3');
  for (const r of extractTableRows(t08.lines, t08Sec23.startLine, t08Sec23.endLine)) {
    const id = stripMd(r.cells[0]);
    if (!/^D([1-9]|1[0-3])$/.test(id)) continue;
    addId({
      id,
      group: 'D',
      summary: truncate(r.cells[1], 68),
      primary: { file: T08_REL, startLine: r.line, endLine: r.line },
      detail: [],
    });
  }
  for (const s of t08.sections) {
    if (s.level === 4 && s.startLine > t08Sec23.startLine && s.startLine <= t08Sec23.endLine) {
      const m = s.title.match(/^(D1[4-7])\s*[—–-]\s*(.+)$/);
      if (!m) continue;
      addId({
        id: m[1],
        group: 'D',
        summary: truncate(m[2], 68),
        primary: { file: T08_REL, startLine: s.startLine, endLine: s.endLine },
        detail: [],
      });
    }
  }

  // GAP-01..09 and ADR-01..09 (SDD §7.1.B, §7.2)
  const sdd71 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('7.1.'), 'SDD 7.1');
  const sdd72 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('7.2.'), 'SDD 7.2');
  for (const r of extractTableRows(sdd.lines, sdd71.startLine, sdd71.endLine)) {
    const id = stripMd(r.cells[0]);
    if (!/^GAP-\d{2}$/.test(id)) continue;
    addId({
      id,
      group: 'GAP',
      summary: truncate(r.cells[2], 68),
      primary: { file: SDD_REL, startLine: r.line, endLine: r.line },
      detail: [],
    });
  }
  for (const r of extractTableRows(sdd.lines, sdd72.startLine, sdd72.endLine)) {
    const id = stripMd(r.cells[0]);
    if (!/^ADR-\d{2}$/.test(id)) continue;
    addId({
      id,
      group: 'ADR',
      summary: truncate(r.cells[1], 68),
      primary: { file: SDD_REL, startLine: r.line, endLine: r.line },
      detail: [],
    });
  }

  // TC-* from T01 §6, T02 §7, T03 §7
  const tcSources = [
    { doc: t01, sec: mustSection(t01, (s) => s.level === 2 && s.title.startsWith('6.'), 'T01 6.') },
    { doc: t02, sec: mustSection(t02, (s) => s.level === 2 && s.title.startsWith('7.'), 'T02 7.') },
    { doc: t03, sec: mustSection(t03, (s) => s.level === 2 && s.title.startsWith('7.'), 'T03 7.') },
  ];
  const tcGroups = new Map();
  for (const { doc, sec } of tcSources) {
    for (const r of extractTableRows(doc.lines, sec.startLine, sec.endLine)) {
      const id = stripMd(r.cells[0]).match(/^(TC-[A-Z]{3}-\d{2})\b/)?.[1];
      if (!id) continue;
      const prefix = id.slice(0, 6);
      const desc = truncate(r.cells[1] || r.cells[2] || '', 68);
      addId({
        id,
        group: 'TC',
        prefix,
        summary: desc,
        primary: { file: doc.rel, startLine: r.line, endLine: r.line },
        detail: [],
      });
      const key = `${prefix}|${doc.rel}`;
      if (!tcGroups.has(key)) {
        tcGroups.set(key, { prefix, file: doc.rel, firstId: id, lastId: id, startLine: r.line, endLine: r.line, count: 0 });
      }
      const g = tcGroups.get(key);
      g.lastId = id;
      g.endLine = r.line;
      g.count += 1;
    }
  }

  // Q1..Q15 defense questions (T08 §5)
  const t08Sec5 = mustSection(t08, (s) => s.level === 2 && s.title.startsWith('5.'), 'T08 5.');
  for (const r of extractTableRows(t08.lines, t08Sec5.startLine, t08Sec5.endLine)) {
    const num = stripMd(r.cells[0]);
    if (!/^([1-9]|1[0-5])$/.test(num)) continue;
    addId({
      id: `Q${num}`,
      group: 'Q',
      summary: truncate(r.cells[1], 70),
      primary: { file: T08_REL, startLine: r.line, endLine: r.line },
      detail: [],
    });
  }

  return { ids, tcGroups: [...tcGroups.values()] };
}

function parseT08UmlTable(t08Doc) {
  const sec4 = mustSection(t08Doc, (s) => s.level === 2 && s.title.startsWith('4.'), 'T08 4.');
  const rows = [];
  for (const r of extractTableRows(t08Doc.lines, sec4.startLine, sec4.endLine)) {
    const first = r.cells[0] || '';
    const numMatch = stripMd(first).match(/^(\d+)\b/);
    if (!numMatch) continue;
    const num = Number(numMatch[1]);
    const task = stripMd(r.cells[1] || '');
    const title = stripMd(r.cells[3] || '');
    const type = stripMd(r.cells[4] || '');
    const figMatch = first.match(/#(fig-\d+)/);
    rows.push({
      num,
      task,
      fig: figMatch ? figMatch[1] : '',
      title,
      type,
    });
  }
  return rows;
}

// ---------- Build Data Model ----------

function buildModel() {
  const coreParsed = CORE_DOCS.map((m) => (m.type === 'sql' ? parseSql(m) : parseMarkdown(m)));
  const detailParsed = DETAIL_DOCS.map((m) => parseMarkdown(m));
  const allParsed = [...coreParsed, ...detailParsed];
  const docsByRel = new Map(allParsed.map((d) => [d.rel, d]));

  const { pumlFiles, types } = parsePumlFiles();
  const designScreens = parseDesignScreens();
  const sddDoc = docsByRel.get(SDD_REL);
  const srsDoc = docsByRel.get(SRS_REL);
  const ddlDoc = docsByRel.get(DDL_REL);
  const t08Doc = docsByRel.get(T08_REL);

  const { controllerSections, routes } = extractRoutes(sddDoc);
  const { ids, tcGroups } = extractIds(docsByRel);

  // Pair inline UML blocks from T04..T07 with the corresponding T08 §4 rows.
  const umlMeta = parseT08UmlTable(t08Doc);
  const inlineUml = [];
  for (const rel of [T04_REL, T05_REL, T06_REL, T07_REL]) {
    const doc = docsByRel.get(rel);
    for (const blk of doc.umlBlocks) inlineUml.push(blk);
  }
  // Map SRS fig anchors to line ranges
  const srsFigMap = new Map();
  for (let i = 0; i < srsDoc.lines.length; i++) {
    const m = srsDoc.lines[i].match(/<a\s+id="(fig-\d+)"\s*><\/a>/i);
    if (m) srsFigMap.set(m[1], i + 1);
  }
  const umlEntries = inlineUml.map((blk, idx) => {
    const meta = umlMeta[idx] || {};
    const figLine = meta.fig ? srsFigMap.get(meta.fig) || null : null;
    return {
      num: meta.num || idx + 1,
      task: meta.task || ROLE_BY_REL.get(blk.file) || '',
      fig: meta.fig || '',
      figLine,
      anchor: blk.anchor,
      title: blk.title || meta.title || '',
      type: meta.type || '',
      file: blk.file,
      startLine: blk.startLine,
      endLine: blk.endLine,
      tokens: blk.tokens,
    };
  });

  // Match 13 SQL tables to SDD §3.2 subsections
  const sdd32 = mustSection(sddDoc, (s) => s.level === 3 && s.title.startsWith('3.2.'), 'SDD 3.2');
  const sddTableSecs = sddDoc.sections.filter(
    (s) => s.level === 4 && s.startLine > sdd32.startLine && s.startLine <= sdd32.endLine && /^\d+\.\s+/.test(s.title)
  );
  const tableMappings = ddlDoc.tables.map((t) => {
    const matched = sddTableSecs.find((s) => s.title.toUpperCase().includes(t.name));
    return {
      ...t,
      sddStartLine: matched ? matched.startLine : null,
      sddEndLine: matched ? matched.endLine : null,
    };
  });

  const totals = {
    docCount: allParsed.length,
    docBytes: allParsed.reduce((sum, d) => sum + d.bytes, 0),
    docLines: allParsed.reduce((sum, d) => sum + d.lineCount, 0),
    docTokens: allParsed.reduce((sum, d) => sum + d.tokens, 0),
    pumlCount: pumlFiles.length,
    pumlBytes: pumlFiles.reduce((sum, p) => sum + p.bytes, 0),
    umlInlineCount: umlEntries.length,
    designDirCount: designScreens.length,
    designPngCount: designScreens.reduce((sum, d) => sum + d.count, 0),
  };

  return {
    coreParsed,
    detailParsed,
    allParsed,
    docsByRel,
    pumlFiles,
    types,
    designScreens,
    controllerSections,
    routes,
    ids,
    tcGroups,
    umlEntries,
    tableMappings,
    totals,
  };
}

// ---------- Markdown Generators ----------

function renderTocShard(title, subtitle, docs, maxLevel = 3) {
  const out = [
    GENERATED_NOTICE,
    `# ${title}`,
    '',
    subtitle,
    '',
  ];
  for (const d of docs) {
    out.push(`## \`${d.rel}\` (${d.lineCount}L · ${fmtKb(d.bytes)} · ~${fmtTok(d.tokens)} tok)`);
    out.push('');
    for (const s of d.sections) {
      if (s.level === 1 || s.level > maxLevel) continue;
      const indent = '  '.repeat(Math.max(0, s.level - 2));
      const anchor = s.anchor ? ` [#${s.anchor}]` : '';
      const shortTitle = truncate(s.title, 46);
      out.push(`${indent}- ${fmtRange(s.startLine, s.endLine)} (~${fmtTok(s.tokens)}) ${shortTitle}${anchor}`);
    }
    out.push('');
  }
  return out.join('\n').trimEnd() + '\n';
}

function renderIdsShard(model) {
  const byGroup = (g) => model.ids.filter((x) => x.group === g);
  const shortRef = (t) => (t ? `\`${ROLE_BY_REL.get(t.file) || path.basename(t.file)}:${fmtRange(t.startLine, t.endLine)}\`` : '—');
  const shortDetails = (arr) => (arr && arr.length ? arr.map(shortRef).join(', ') : '—');

  const out = [
    GENERATED_NOTICE,
    '# Sổ cái mã định danh chuẩn (`ids.md`)',
    '',
    'Tọa độ dùng ký hiệu ngắn `ROLE:Lstart-Lend` — gọi `read_file` đúng khoảng dòng hoặc `node docs/index/docs-index.mjs lookup "<mã>"`. Quay lại [INDEX.md](INDEX.md).',
    'Khóa tệp: `SDD` `docs/SDD_BonsaiCare.md` · `SRS` `docs/SRS_BonsaiCare.md` · `T00` `docs/requirements/T00_boi_canh_va_pham_vi.md` · `T01` `docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md` · `T02` `docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md` · `T03` `docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md` · `T08` `docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md`.',
    '',
    '## 1. Tác nhân & Giả định (`ACT`, `A`)',
    '',
    '| Mã | Tóm tắt | Chính | Chi tiết |',
    '| :--- | :--- | :--- | :--- |',
  ];
  for (const x of [...byGroup('ACT'), ...byGroup('A')]) {
    out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 36))} | ${shortRef(x.primary)} | ${shortDetails(x.detail)} |`);
  }

  out.push('', '## 2. Yêu cầu chức năng & mở rộng (`FR`, `EX`)', '', '| Mã | Tóm tắt | SRS | T01–T03 |', '| :--- | :--- | :--- | :--- |');
  for (const x of [...byGroup('FR'), ...byGroup('EX')]) {
    out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 36))} | ${shortRef(x.primary)} | ${shortDetails(x.detail)} |`);
  }

  out.push('', '## 3. Ca sử dụng (`UC`)', '', '| Mã | Tên ca sử dụng | SRS §7 | T01–T03 |', '| :--- | :--- | :--- | :--- |');
  for (const x of byGroup('UC')) {
    out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 38))} | ${shortRef(x.primary)} | ${shortDetails(x.detail)} |`);
  }

  out.push('', '## 4. Quy tắc nghiệp vụ (`BR`, `BR-PRD`, `EX04-BR`, `EX05-BR`, `PAY-BR`)', '', '| Mã | Tên / Tóm tắt | Chính | Chi tiết |', '| :--- | :--- | :--- | :--- |');
  for (const g of ['BR', 'BR-PRD', 'EX04-BR', 'EX05-BR', 'PAY-BR']) {
    for (const x of byGroup(g)) {
      out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 36))} | ${shortRef(x.primary)} | ${shortDetails(x.detail)} |`);
    }
  }

  out.push('', '## 5. Yêu cầu phi chức năng (`NFR`)', '', '| Mã | Tóm tắt | SRS | T03 |', '| :--- | :--- | :--- | :--- |');
  for (const x of byGroup('NFR')) {
    out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 36))} | ${shortRef(x.primary)} | ${shortDetails(x.detail)} |`);
  }

  out.push('', '## 6. Quyết định đã chốt (`D1`–`D17`) & `ADR-01`–`ADR-09`', '', '| Mã | Chủ đề | Nguồn |', '| :--- | :--- | :--- |');
  for (const x of [...byGroup('D'), ...byGroup('ADR')]) {
    out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 40))} | ${shortRef(x.primary)} |`);
  }

  out.push('', '## 7. Khoảng cách mã nguồn (`GAP-01`–`GAP-09`)', '', '| Mã | Mục tiêu cài đặt | SDD |', '| :--- | :--- | :--- |');
  for (const x of byGroup('GAP')) {
    out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 40))} | ${shortRef(x.primary)} |`);
  }

  out.push('', `## 8. Nhóm kiểm thử dự kiến (\`TC-*\`, tổng ${byGroup('TC').length} ca)`, '', '| Nhóm | Khoảng mã | SL | Nguồn |', '| :--- | :--- | :-: | :--- |');
  for (const g of model.tcGroups) {
    out.push(`| \`${g.prefix}-*\` | \`${g.firstId}\`..\`${g.lastId}\` | ${g.count} | \`${ROLE_BY_REL.get(g.file)}:${fmtRange(g.startLine, g.endLine)}\` |`);
  }

  out.push('', '## 9. 15 Câu hỏi gợi ý bảo vệ (`Q1`–`Q15`)', '', '| Mã | Câu hỏi | T08 §5 |', '| :--- | :--- | :--- |');
  for (const x of byGroup('Q')) {
    out.push(`| \`${x.id}\` | ${escCell(truncate(x.summary, 42))} | ${shortRef(x.primary)} |`);
  }

  return out.join('\n') + '\n';
}

function renderCodeMapShard(model) {
  const { pumlCount, umlInlineCount } = model.totals;
  const sdd = model.docsByRel.get(SDD_REL);
  const t05 = model.docsByRel.get(T05_REL);
  const t07 = model.docsByRel.get(T07_REL);
  const sdd24 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('2.4.'), 'SDD 2.4');
  const sdd42 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('4.2.'), 'SDD 4.2');
  const sdd52 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('5.2.'), 'SDD 5.2');
  const sdd61 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('6.1.'), 'SDD 6.1');
  const sdd63 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('6.3.'), 'SDD 6.3');
  const sdd44 = mustSection(sdd, (s) => s.level === 3 && s.title.startsWith('4.4.'), 'SDD 4.4');

  const out = [
    GENERATED_NOTICE,
    '# Bản đồ kỹ thuật phục vụ cài đặt (`code-map.md`)',
    '',
    `Ánh xạ trực tiếp: **13 bảng SQL · 06 Controller/HTTP routes · Phân hệ & Design Patterns · ${pumlCount + umlInlineCount} sơ đồ UML · 31 thư mục UI**. Quay lại [INDEX.md](INDEX.md).`,
    '',
    '## 1. 13 Bảng Cơ sở dữ liệu (`database.sql` ↔ `SDD §3.2`)',
    '',
    '| # | Bảng | `database.sql` | `SDD §3.2` |',
    '| :-: | :--- | :--- | :--- |',
  ];
  for (const t of model.tableMappings) {
    const sddCell = t.sddStartLine ? mdRef(SDD_REL, t.sddStartLine, t.sddEndLine, `SDD:${fmtRange(t.sddStartLine, t.sddEndLine)}`) : '—';
    out.push(`| ${t.index} | \`${t.name}\` | ${mdRef(DDL_REL, t.startLine, t.endLine, `DDL:${fmtRange(t.startLine, t.endLine)}`)} | ${sddCell} |`);
  }

  out.push('', '## 2. 06 Controller & Tuyến HTTP MVC (`SDD §5.1`)', '', '| Controller | `SDD §5.1` | Tuyến chính | Template |', '| :--- | :--- | :--- | :--- |');
  const tplByCtrl = {
    AuthController: '`index`, `auth/login`, `auth/register`',
    ProductController: '`catalog/{list,detail,manage,form}`',
    InventoryController: '`inventory/{list,restock,receipts}`',
    CartController: '`cart/index` (gộp `/sales/checkout`)',
    VoucherController: '`voucher/{list,form}` (gộp threshold)',
    OrderController: '`order/{list,detail}`',
  };
  for (const cs of model.controllerSections) {
    const name = cs.title.match(/^\d+\.\s+([A-Za-z]+Controller)/)?.[1] || cs.title;
    const ctrlRoutes = model.routes.filter((r) => r.controller === name);
    const routeList = ctrlRoutes.map((r) => `\`${r.method} ${r.url}\``).join(', ');
    out.push(`| \`${name}\` | ${mdRef(SDD_REL, cs.startLine, cs.endLine, `SDD:${fmtRange(cs.startLine, cs.endLine)}`)} | ${routeList} | ${tplByCtrl[name] || '—'} |`);
  }

  const dtoSec = findSection(sdd, (s) => s.level === 4 && s.title.includes('Form DTO'));
  if (dtoSec) {
    out.push('', `> **Form DTO cốt lõi:** ${mdRef(SDD_REL, dtoSec.startLine, dtoSec.endLine, `SDD:${fmtRange(dtoSec.startLine, dtoSec.endLine)}`)} · **Bảo mật:** ${mdRef(SDD_REL, sdd61.startLine, sdd61.endLine, `SDD §6.1:${fmtRange(sdd61.startLine, sdd61.endLine)}`)} · **Xử lý lỗi & Log:** ${mdRef(SDD_REL, sdd63.startLine, sdd63.endLine, `SDD §6.3:${fmtRange(sdd63.startLine, sdd63.endLine)}`)} · **State Machine:** ${mdRef(SDD_REL, sdd44.startLine, sdd44.endLine, `SDD §4.4:${fmtRange(sdd44.startLine, sdd44.endLine)}`)}.`);
  }

  out.push('', '## 3. Phân hệ & Mẫu thiết kế (`SDD §2.4`, `§4.2`)', '', '| Chủ đề | Tham chiếu chính | Tham chiếu bổ sung |', '| :--- | :--- | :--- |');
  out.push(`| 07 phân hệ, Salespoint vs nhóm, Slot-Hook-Interface | ${mdRef(SDD_REL, sdd24.startLine, sdd24.endLine, `SDD §2.4:${fmtRange(sdd24.startLine, sdd24.endLine)}`)} | [class.puml](../../docs/uml/architecture/class.puml), ${mdRef(T07_REL, 1, t07.lineCount, 'T07')} |`);
  const sdd42Subs = sdd.sections.filter((s) => s.level === 4 && s.startLine > sdd42.startLine && s.startLine <= sdd42.endLine);
  for (const sub of sdd42Subs) {
    let extra = '—';
    if (sub.title.includes('4.2.1')) {
      const s = findSection(t05, (x) => x.level === 2 && x.title.startsWith('5.'));
      extra = s ? mdRef(T05_REL, s.startLine, s.endLine, `T05 §5:${fmtRange(s.startLine, s.endLine)}`) : '—';
    } else if (sub.title.includes('4.2.4')) {
      const s = findSection(t05, (x) => x.level === 3 && x.title.startsWith('6.1.'));
      extra = s ? mdRef(T05_REL, s.startLine, s.endLine, `T05 §6.1:${fmtRange(s.startLine, s.endLine)}`) : '—';
    }
    out.push(`| ${escCell(truncate(sub.title, 62))} | ${mdRef(SDD_REL, sub.startLine, sub.endLine, `SDD:${fmtRange(sub.startLine, sub.endLine)}`)} | ${extra} |`);
  }

  out.push('', `## 4. ${pumlCount + umlInlineCount} Sơ đồ UML (${pumlCount} tệp \`.puml\` độc lập + ${umlInlineCount} sơ đồ \`T04\`–\`T07\`)`, '', '### 4.1. Sơ đồ `.puml` độc lập (`architecture/`, `entity`, `srs/`)', '', '| Tệp | Nhóm | Dòng | Tiêu đề |', '| :--- | :---: | :-: | :--- |');
  for (const p of model.pumlFiles) {
    out.push(`| [${p.name}.puml](${relLinkFromIndex(p.rel)}) | ${p.group} | ${p.lineCount} | ${escCell(truncate(p.title || p.name, 62))} |`);
  }

  out.push('', `### 4.2. ${umlInlineCount} Sơ đồ nhúng trong \`T04\`–\`T07\``, '', '| # | SRS | Tiêu đề | PlantUML (`T04`–`T07`) |', '| :-: | :--- | :--- | :--- |');
  for (const u of model.umlEntries) {
    const srsCell = u.fig && u.figLine ? mdRef(SRS_REL, u.figLine, u.figLine, `#${u.fig}`) : '*(D02)*';
    out.push(`| ${u.num} | ${srsCell} | ${escCell(truncate(u.title, 56))} | ${mdRef(u.file, u.startLine, u.endLine, `${u.task}:${fmtRange(u.startLine, u.endLine)}`)} |`);
  }

  out.push('', `## 5. 31 Thư mục Màn hình UI (\`docs/design/00..30/\`)`, '', `Ánh xạ tổng quan 11 section: ${mdRef(SDD_REL, sdd52.startLine, sdd52.endLine, `SDD §5.2:${fmtRange(sdd52.startLine, sdd52.endLine)}`)}. Không đọc \`desktop.js\`/\`anh.html\`.`, '', '| Thư mục | PNG | Frames | Template Thymeleaf mục tiêu |', '| :--- | :-: | :--- | :--- |');
  for (const d of model.designScreens) {
    const frames = d.frameIds.length <= 4 ? d.frameIds.join(', ') : `${d.frameIds[0]}..${d.frameIds[d.frameIds.length - 1]}`;
    out.push(`| \`${d.dir}\` | ${d.count} | ${escCell(frames)} | ${escCell(d.template || '—')} |`);
  }

  return out.join('\n') + '\n';
}

function renderIndexShard(model, shardStats) {
  const sdd = model.docsByRel.get(SDD_REL);
  const srs = model.docsByRel.get(SRS_REL);
  const t01 = model.docsByRel.get(T01_REL);
  const t02 = model.docsByRel.get(T02_REL);
  const t03 = model.docsByRel.get(T03_REL);
  const t04 = model.docsByRel.get(T04_REL);
  const t05 = model.docsByRel.get(T05_REL);
  const t06 = model.docsByRel.get(T06_REL);
  const t07 = model.docsByRel.get(T07_REL);
  const t08 = model.docsByRel.get(T08_REL);
  const ddl = model.docsByRel.get(DDL_REL);

  const rng = (doc, pred, label) => {
    const s = findSection(doc, pred);
    return s ? mdRef(doc.rel, s.startLine, s.endLine, `${label}:${fmtRange(s.startLine, s.endLine)}`) : '—';
  };
  const joinRefs = (...xs) => xs.filter((x) => x !== '—').join(' · ');

  const totalShardBytes = shardStats.reduce((sum, s) => sum + s.bytes, 0);
  const totalShardTokens = shardStats.reduce((sum, s) => sum + s.tokens, 0);

  const out = [
    GENERATED_NOTICE,
    '# Mục lục trung tâm tài liệu `OOSD-BonsaiCare` (`INDEX.md`)',
    '',
    `Kho tài liệu gốc: **${model.totals.docCount} tệp** (${fmtKb(model.totals.docBytes)}, ~${fmtTok(model.totals.docTokens)} tok) + ${model.totals.pumlCount} \`.puml\` + ${model.totals.designDirCount} thư mục UI (${model.totals.designPngCount} PNG).`,
    `Bộ 5 shard Markdown trong \`docs/index/\`: **${fmtKb(totalShardBytes)} (~${fmtTok(totalShardTokens)} tok)** — chỉ đọc đúng 1 shard hoặc chạy \`lookup\` rồi \`read_file\` theo khoảng dòng.`,
    '',
    '## 1. Quy trình tra cứu 3 bước',
    '',
    '1. Chạy `node docs/index/docs-index.mjs lookup "<mã|từ khóa>"` **hoặc** mở đúng 1 shard bên dưới.',
    '2. Lấy tọa độ `file:Lstart-Lend` rồi gọi `read_file` với `StartLine` / `EndLine`.',
    '3. Chỉ mở `T00`–`T07` khi cần luồng phụ, ngoại lệ, mã PlantUML hoặc `TC-*` chi tiết.',
    '',
    '## 2. Nguồn chuẩn (Source of Truth) & Tệp không đọc thô',
    '',
    '| Ưu tiên | Nguồn | Vai trò |',
    '| :-: | :--- | :--- |',
    '| 1 | `docs/SDD_BonsaiCare.md` | Thiết kế mục tiêu `D03` (kiến trúc, 13 bảng, Patterns, HTTP MVC, `GAP-01..09`, `ADR-01..09`) |',
    '| 2 | `database.sql` | DDL SQL chuẩn cho 13 bảng dữ liệu |',
    '| 3 | `docs/SRS_BonsaiCare.md` | Đặc tả yêu cầu & nghiệm thu `D01` (`FR`, `EX`, `BR`, `NFR`, `UC`) |',
    '| 4 | `docs/reports/T08_*.md` | Quyết định `D1`–`D17`, truy vết end-to-end, 15 câu bảo vệ, script xuất UML |',
    '| 5 | `T01`–`T03` / `T04`–`T07` | Chi tiết quy tắc `BR-PRD`/`EX04`/`EX05`/`PAY`, ca `TC-*`, PlantUML |',
    '| — | **Không đọc thô** | `docs/archive/*.docx`, `docs/design/desktop.js`, `docs/design/anh.html`, `docs/index/index.json` |',
    '',
    '## 3. Định tuyến nhanh theo 09 cụm công việc',
    '',
    '| Cụm / Phân hệ | Cài đặt nhanh (`SDD` / `DDL`) | Nghiệp vụ & Chi tiết (`SRS` / `T0x`) |',
    '| :--- | :--- | :--- |',
    `| **1. Accounts, Auth & Phân quyền** | ${joinRefs(rng(sdd, (s) => s.level === 4 && s.title.includes('AuthController'), 'SDD §5.1'), rng(sdd, (s) => s.level === 3 && s.title.startsWith('6.1.'), 'SDD §6.1'))} | ${joinRefs(rng(srs, (s) => s.title.startsWith('3.1.'), 'SRS §3.1'), rng(t03, (s) => s.level === 3 && s.title.startsWith('4.1.'), 'T03 §4.1'), rng(t06, (s) => s.level === 2 && s.title.startsWith('3.'), 'T06 §3'))} |`,
    `| **2. Product Catalog & \`EX-04\`** | ${joinRefs(rng(sdd, (s) => s.level === 4 && s.title.includes('ProductController'), 'SDD §5.1'), rng(sdd, (s) => s.level === 4 && s.title.includes('`PRODUCT`'), 'SDD §3.2'))} | ${joinRefs(rng(srs, (s) => s.title.startsWith('3.2.'), 'SRS §3.2'), rng(t01, (s) => s.level === 2 && s.title.startsWith('4.'), 'T01 §4'), rng(t04, (s) => s.level === 2 && s.title.startsWith('6.'), 'T04 §6'))} |`,
    `| **3. Inventory & \`StockReceipt\`** | ${joinRefs(rng(sdd, (s) => s.level === 4 && s.title.includes('InventoryController'), 'SDD §5.1'), rng(sdd, (s) => s.level === 4 && s.title.includes('STOCK_RECEIPT'), 'SDD §3.2'))} | ${joinRefs(rng(t02, (s) => s.level === 3 && s.title.startsWith('3.2.'), 'T02 §3.2'), rng(t02, (s) => s.level === 3 && s.title.startsWith('6.2.'), 'T02 §6.2'))} |`,
    `| **4. Voucher & Decorator \`EX-05\`** | ${joinRefs(rng(sdd, (s) => s.level === 4 && s.title.includes('VoucherController'), 'SDD §5.1'), rng(sdd, (s) => s.level === 4 && s.title.includes('4.2.1'), 'SDD §4.2.1'))} | ${joinRefs(rng(t02, (s) => s.level === 3 && s.title.startsWith('4.2.'), 'T02 §4.2'), rng(t05, (s) => s.level === 2 && s.title.startsWith('5.'), 'T05 §5'))} |`,
    `| **5. Cart & Checkout** | ${joinRefs(rng(sdd, (s) => s.level === 4 && s.title.includes('CartController'), 'SDD §5.1'), rng(sdd, (s) => s.level === 3 && s.title.startsWith('3.3.'), 'SDD §3.3'))} | ${joinRefs(rng(t02, (s) => s.level === 3 && s.title.startsWith('5.1.'), 'T02 §5.1'), rng(t05, (s) => s.level === 2 && s.title.startsWith('3.'), 'T05 §3'))} |`,
    `| **6. Simulated Payments (\`D15\`/\`D17\`)** | ${rng(sdd, (s) => s.level === 4 && s.title.includes('4.2.4'), 'SDD §4.2.4')} | ${joinRefs(rng(t02, (s) => s.level === 3 && s.title.startsWith('4.5.'), 'T02 §4.5'), rng(t05, (s) => s.level === 3 && s.title.startsWith('6.1.'), 'T05 §6.1'))} |`,
    `| **7. Order History (\`FR-12\`/\`A-07\`)** | ${joinRefs(rng(sdd, (s) => s.level === 4 && s.title.includes('OrderController'), 'SDD §5.1'), rng(sdd, (s) => s.level === 3 && s.title.startsWith('4.4.'), 'SDD §4.4'))} | ${joinRefs(rng(t03, (s) => s.level === 3 && s.title.startsWith('3.3.'), 'T03 §3.3'), rng(t06, (s) => s.level === 2 && s.title.startsWith('4.'), 'T06 §4'))} |`,
    `| **8. Kiến trúc, DB, Error & UI** | ${joinRefs(rng(sdd, (s) => s.level === 3 && s.title.startsWith('2.4.'), 'SDD §2.4'), mdRef(DDL_REL, 1, ddl.lineCount, `DDL:L1-${ddl.lineCount}`), rng(sdd, (s) => s.level === 3 && s.title.startsWith('5.2.'), 'SDD §5.2'), rng(sdd, (s) => s.level === 3 && s.title.startsWith('6.3.'), 'SDD §6.3'))} | ${joinRefs(rng(t06, (s) => s.level === 2 && s.title.startsWith('6.'), 'T06 §6'), rng(t07, (s) => s.level === 2 && s.title.startsWith('5.'), 'T07 §5'))} |`,
    `| **9. \`D1–D17\`, \`TC-*\`, Bảo vệ & UML** | ${joinRefs(rng(sdd, (s) => s.level === 3 && s.title.startsWith('7.1.'), 'SDD §7.1'), rng(sdd, (s) => s.level === 3 && s.title.startsWith('7.2.'), 'SDD §7.2'))} | ${joinRefs(rng(t08, (s) => s.level === 3 && s.title.startsWith('2.3.'), 'T08 §2.3'), rng(t08, (s) => s.level === 2 && s.title.startsWith('3.'), 'T08 §3'), rng(t08, (s) => s.level === 3 && s.title.includes('Xuất lại'), 'T08 export'), rng(t08, (s) => s.level === 2 && s.title.startsWith('5.'), 'T08 §5'))} |`,
    '',
    '## 4. Danh mục các shard trong `docs/index/`',
    '',
    '| Tệp | Dòng | Kích thước | ~Token | Dùng khi |',
    '| :--- | :-: | :-: | :-: | :--- |',
  ];
  for (const st of shardStats) {
    out.push(`| [${st.name}](${st.name}) | ${st.lines} | ${fmtKb(st.bytes)} | ~${fmtTok(st.tokens)} | ${st.desc} |`);
  }

  out.push(
    '',
    '## 5. Lệnh CLI (`node docs/index/docs-index.mjs`)',
    '',
    '```powershell',
    'node docs/index/docs-index.mjs lookup "PAY-BR03"',
    'node docs/index/docs-index.mjs lookup "POST /sales/checkout"',
    'node docs/index/docs-index.mjs lookup "STOCK_RECEIPT"',
    'node docs/index/docs-index.mjs lookup "ton kho" --max 10',
    'node docs/index/docs-index.mjs build   # tái sinh toàn bộ chỉ mục sau khi sửa tài liệu',
    'node docs/index/docs-index.mjs check   # kiểm tra không sót tệp, sai dòng, hoặc lệch chỉ mục',
    'node docs/index/docs-index.mjs stats   # thống kê dung lượng & ước lượng token',
    '```',
  );

  return out.join('\n') + '\n';
}

function generateArtifacts(model) {
  const tocCore = renderTocShard(
    'Mục lục nhóm tài liệu lõi (`toc-core.md`)',
    'Gồm `SDD`, `SRS`, `database.sql`, `T08`, `README.md` (`H2`–`H3`; mọi `H4` có trong `index.json` cho `lookup`). Định dạng: `Lstart-Lend (~tok) Tiêu đề [#anchor]`. Quay lại [INDEX.md](INDEX.md).',
    model.coreParsed,
    3
  );
  const tocDetail = renderTocShard(
    'Mục lục nhóm tài liệu chi tiết (`toc-detail.md`)',
    'Gồm `T00`–`T07`, `docs/project/*` và các `README.md` con (`H2`–`H3`; mọi `H4` vẫn có trong `index.json` cho `lookup`). Định dạng: `Lstart-Lend (~tok) Tiêu đề [#anchor]`. Quay lại [INDEX.md](INDEX.md).',
    model.detailParsed,
    3
  );
  const idsMd = renderIdsShard(model);
  const codeMapMd = renderCodeMapShard(model);

  const countInfo = (name, content, desc) => {
    const bytes = Buffer.byteLength(content, 'utf8');
    return { name, lines: splitLines(content).length, bytes, tokens: estTokens(bytes), desc };
  };

  // First pass to measure INDEX.md self-size accurately (converges in 2 passes)
  let indexMd = '';
  let prevLen = -1;
  for (let pass = 0; pass < 3; pass++) {
    const stats = [
      countInfo('INDEX.md', indexMd || 'x'.repeat(5000), 'Định tuyến trung tâm theo phân hệ & lệnh CLI'),
      countInfo('ids.md', idsMd, 'Sổ cái mã `ACT`, `A`, `FR`, `EX`, `UC`, `BR`, `NFR`, `D`, `ADR`, `GAP`, `TC`, `Q`'),
      countInfo('code-map.md', codeMapMd, `13 bảng SQL, 06 Controller/route, Patterns, ${model.totals.pumlCount + model.totals.umlInlineCount} UML, 31 thư mục UI`),
      countInfo('toc-core.md', tocCore, 'Mục lục `H2`–`H3` cho `SDD`, `SRS`, `database.sql`, `T08`, `README`'),
      countInfo('toc-detail.md', tocDetail, 'Mục lục `H2`–`H3` cho `T00`–`T07`, `project/*`, `README` con'),
    ];
    indexMd = renderIndexShard(model, stats);
    if (indexMd.length === prevLen) break;
    prevLen = indexMd.length;
  }

  const indexJson = {
    generatedBy: 'docs/index/docs-index.mjs',
    totals: model.totals,
    files: model.allParsed.map((d) => ({
      rel: d.rel,
      role: d.role,
      priority: d.priority,
      bytes: d.bytes,
      lineCount: d.lineCount,
      tokens: d.tokens,
    })),
    sections: model.allParsed.flatMap((d) => d.sections.map((s) => ({
      file: s.file,
      role: s.role,
      priority: d.priority,
      level: s.level,
      title: s.title,
      anchor: s.anchor,
      startLine: s.startLine,
      endLine: s.endLine,
      tokens: s.tokens,
    }))),
    ids: model.ids,
    tables: model.tableMappings,
    routes: model.routes,
    types: model.types,
    uml: {
      pumlFiles: model.pumlFiles,
      inline: model.umlEntries,
    },
    designScreens: model.designScreens,
  };

  return {
    'INDEX.md': indexMd,
    'ids.md': idsMd,
    'code-map.md': codeMapMd,
    'toc-core.md': tocCore,
    'toc-detail.md': tocDetail,
    'index.json': JSON.stringify(indexJson, null, 2) + '\n',
  };
}

// ---------- CLI Commands ----------

function cmdBuild() {
  const model = buildModel();
  const artifacts = generateArtifacts(model);
  fs.mkdirSync(INDEX_DIR, { recursive: true });
  for (const [name, content] of Object.entries(artifacts)) {
    fs.writeFileSync(path.join(INDEX_DIR, name), content, 'utf8');
  }
  console.log(`Built ${Object.keys(artifacts).length} index files in docs/index/:`);
  for (const [name, content] of Object.entries(artifacts)) {
    const bytes = Buffer.byteLength(content, 'utf8');
    console.log(`  ${name.padEnd(16)} ${String(splitLines(content).length).padStart(5)} L  ${fmtKb(bytes).padStart(8)}  ~${fmtTok(estTokens(bytes))} tok`);
  }
  console.log(`Indexed: ${model.totals.docCount} docs, ${model.ids.length} IDs, ${model.tableMappings.length} SQL tables, ${model.routes.length} routes, ${model.types.length} UML types, ${model.umlEntries.length + model.pumlFiles.length} UML diagrams, ${model.designScreens.length} UI dirs.`);
}

function cmdStats() {
  const model = buildModel();
  const mdFiles = ['INDEX.md', 'ids.md', 'code-map.md', 'toc-core.md', 'toc-detail.md'];
  console.log('=== Source Corpus ===');
  console.log(`  Docs (MD + SQL): ${model.totals.docCount} files | ${model.totals.docLines} L | ${fmtKb(model.totals.docBytes)} | ~${fmtTok(model.totals.docTokens)} tok`);
  console.log(`  Standalone PUML: ${model.totals.pumlCount} files | ${fmtKb(model.totals.pumlBytes)}`);
  console.log(`  UI Design PNGs : ${model.totals.designDirCount} dirs | ${model.totals.designPngCount} PNGs`);
  console.log('=== Agent Index Layer ===');
  const agentsPath = path.join(REPO_ROOT, 'AGENTS.md');
  if (fs.existsSync(agentsPath)) {
    const raw = fs.readFileSync(agentsPath, 'utf8');
    const b = Buffer.byteLength(raw, 'utf8');
    console.log(`  AGENTS.md        ${String(splitLines(raw).length).padStart(4)} L | ${fmtKb(b).padStart(8)} | ~${fmtTok(estTokens(b))} tok`);
  }
  let sumB = 0;
  for (const name of mdFiles) {
    const fp = path.join(INDEX_DIR, name);
    if (!fs.existsSync(fp)) {
      console.log(`  ${name.padEnd(16)} MISSING`);
      continue;
    }
    const raw = fs.readFileSync(fp, 'utf8');
    const b = Buffer.byteLength(raw, 'utf8');
    sumB += b;
    console.log(`  ${name.padEnd(16)} ${String(splitLines(raw).length).padStart(4)} L | ${fmtKb(b).padStart(8)} | ~${fmtTok(estTokens(b))} tok`);
  }
  const pct = ((sumB / model.totals.docBytes) * 100).toFixed(1);
  console.log(`  TOTAL MD SHARDS  ${fmtKb(sumB).padStart(15)} | ~${fmtTok(estTokens(sumB))} tok (${pct}% of source corpus)`);
  const jsonPath = path.join(INDEX_DIR, 'index.json');
  if (fs.existsSync(jsonPath)) {
    const b = fs.statSync(jsonPath).size;
    console.log(`  index.json (CLI) ${fmtKb(b).padStart(15)} (for lookup only — do not read raw)`);
  }
}

function cmdCheck() {
  const errors = [];
  const model = buildModel();
  const artifacts = generateArtifacts(model);
  const indexedDocs = new Set(model.allParsed.map((d) => d.rel));
  const indexedPuml = new Set(model.pumlFiles.map((p) => p.rel));

  // 1. Check no orphaned .md in docs/ (excluding docs/index/) or .puml in docs/uml/
  const diskMd = listFilesRecursive(path.join(REPO_ROOT, 'docs'), (n) => n.endsWith('.md'))
    .map((f) => toPosix(path.relative(REPO_ROOT, f)))
    .filter((rel) => !rel.startsWith('docs/index/'));
  for (const rel of diskMd) {
    if (!indexedDocs.has(rel)) errors.push(`Unindexed markdown file: ${rel}`);
  }
  const diskPuml = listFilesRecursive(path.join(REPO_ROOT, 'docs', 'uml'), (n) => n.endsWith('.puml'))
    .map((f) => toPosix(path.relative(REPO_ROOT, f)));
  for (const rel of diskPuml) {
    if (!indexedPuml.has(rel)) errors.push(`Unindexed puml file: ${rel}`);
  }

  // 2. Check all line ranges valid
  const lineMap = new Map(model.allParsed.map((d) => [d.rel, d.lineCount]));
  for (const p of model.pumlFiles) lineMap.set(p.rel, p.lineCount);
  const checkRange = (label, file, s, e) => {
    const max = lineMap.get(file);
    if (!max) { errors.push(`Missing file for ${label}: ${file}`); return; }
    if (!Number.isInteger(s) || !Number.isInteger(e) || s < 1 || e < s || e > max) {
      errors.push(`Invalid line range for ${label}: ${file}:${s}-${e} (max ${max})`);
    }
  };
  for (const d of model.allParsed) {
    for (const s of d.sections) checkRange(`section ${s.title}`, s.file, s.startLine, s.endLine);
  }
  for (const id of model.ids) {
    checkRange(`id ${id.id}`, id.primary.file, id.primary.startLine, id.primary.endLine);
    for (const dt of id.detail) checkRange(`id ${id.id} detail`, dt.file, dt.startLine, dt.endLine);
  }
  for (const t of model.tableMappings) checkRange(`table ${t.name}`, t.file, t.startLine, t.endLine);
  for (const r of model.routes) checkRange(`route ${r.method} ${r.url}`, r.file, r.startLine, r.endLine);
  for (const ty of model.types) checkRange(`type ${ty.name}`, ty.file, ty.startLine, ty.endLine);
  for (const u of model.umlEntries) checkRange(`uml #${u.num}`, u.file, u.startLine, u.endLine);

  // 3. Check required IDs and counts
  const idSet = new Set(model.ids.map((x) => x.id));
  const expectRange = (prefix, from, to, pad = 2) => {
    for (let i = from; i <= to; i++) {
      const code = `${prefix}${String(i).padStart(pad, '0')}`;
      if (!idSet.has(code)) errors.push(`Missing required ID: ${code}`);
    }
  };
  expectRange('FR-', 1, 12);
  if (!idSet.has('EX-04')) errors.push('Missing required ID: EX-04');
  if (!idSet.has('EX-05')) errors.push('Missing required ID: EX-05');
  expectRange('BR-', 1, 10);
  expectRange('BR-PRD-', 1, 8);
  expectRange('EX04-BR', 1, 5);
  expectRange('EX05-BR', 1, 8);
  expectRange('PAY-BR', 1, 6);
  expectRange('NFR-', 1, 7);
  expectRange('A-', 1, 12);
  expectRange('ACT-', 1, 3);
  expectRange('D', 1, 17, 0);
  expectRange('GAP-', 1, 9);
  expectRange('ADR-', 1, 9);
  expectRange('Q', 1, 15, 0);
  const ucCount = model.ids.filter((x) => x.group === 'UC').length;
  if (ucCount !== 8) errors.push(`Expected 8 Use Cases, got ${ucCount}`);
  if (model.tableMappings.length !== 13) errors.push(`Expected 13 SQL tables, got ${model.tableMappings.length}`);
  if (model.designScreens.length !== 31) errors.push(`Expected 31 UI design directories, got ${model.designScreens.length}`);
  if (model.umlEntries.length !== 15) errors.push(`Expected 15 inline UML blocks in T04-T07, got ${model.umlEntries.length}`);

  // 4. Compare generated content vs disk (normalize CRLF -> LF)
  for (const [name, expected] of Object.entries(artifacts)) {
    const fp = path.join(INDEX_DIR, name);
    if (!fs.existsSync(fp)) {
      errors.push(`Missing generated artifact: docs/index/${name}`);
      continue;
    }
    const actual = fs.readFileSync(fp, 'utf8').replace(/\r\n/g, '\n');
    const expNorm = expected.replace(/\r\n/g, '\n');
    if (actual !== expNorm) {
      errors.push(`Out-of-date artifact: docs/index/${name} (run build)`);
    }
  }

  // 5. Sanity: no undefined / NaN in generated markdown
  for (const [name, content] of Object.entries(artifacts)) {
    if (!name.endsWith('.md')) continue;
    if (/\bundefined\b|\bNaN\b/.test(content)) {
      errors.push(`Unexpected undefined/NaN token inside docs/index/${name}`);
    }
  }

  if (errors.length > 0) {
    console.error(`CHECK FAILED (${errors.length} issue(s)):`);
    for (const e of errors) console.error(`  - ${e}`);
    process.exit(1);
  }
  console.log(`CHECK OK: ${model.totals.docCount} docs, ${model.pumlFiles.length} standalone .puml, ${model.umlEntries.length} inline UML, ${model.tableMappings.length} tables, ${model.routes.length} routes, ${model.ids.length} IDs, ${model.designScreens.length} UI dirs.`);
}

function cmdLookup(args) {
  let max = 8;
  let showAll = false;
  const queryParts = [];
  for (let i = 0; i < args.length; i++) {
    if (args[i] === '--all') { showAll = true; continue; }
    if (args[i] === '--max' && i + 1 < args.length) { max = Math.max(1, Number(args[++i]) || 8); continue; }
    queryParts.push(args[i]);
  }
  const rawQuery = queryParts.join(' ').trim();
  if (!rawQuery) {
    console.error('Usage: node docs/index/docs-index.mjs lookup <query...> [--max N] [--all]');
    process.exit(1);
  }

  const jsonPath = path.join(INDEX_DIR, 'index.json');
  if (!fs.existsSync(jsonPath)) {
    console.error('docs/index/index.json not found. Run: node docs/index/docs-index.mjs build');
    process.exit(1);
  }
  const idx = JSON.parse(fs.readFileSync(jsonPath, 'utf8'));
  const qFold = foldVi(rawQuery);
  const qUpper = rawQuery.toUpperCase();
  const qTokens = qFold.split(/\s+/).filter(Boolean);
  const isRouteQuery = /^(GET|POST|PUT|DELETE|PATCH)\s+\//i.test(rawQuery) || rawQuery.startsWith('/');
  const results = [];

  const scoreMatch = (key, text, priority = 5, exactBonus = 0) => {
    const kFold = foldVi(key);
    const tFold = foldVi(`${key} ${text}`);
    let score = 0;
    if (kFold === qFold) score = 1000 + exactBonus;
    else if (qFold.length >= 2 && kFold.startsWith(qFold)) score = 700 + exactBonus;
    else if (qTokens.length > 0 && qTokens.every((tk) => kFold.includes(tk))) score = 500;
    else if (qTokens.length > 0 && qTokens.every((tk) => tFold.includes(tk))) score = 320;
    else if (qTokens.length > 1) {
      const hit = qTokens.filter((tk) => tFold.includes(tk)).length;
      if (hit >= Math.ceil(qTokens.length * 0.7)) score = 140 + hit * 20;
    }
    if (score === 0) return 0;
    // Prefer canonical higher-priority sources
    return score + (12 - Math.min(11, priority)) * 4;
  };

  // IDs
  for (const item of idx.ids) {
    const prio = PRIORITY_BY_REL.get(item.primary.file) ?? 6;
    const sc = scoreMatch(item.id, item.summary, prio, 120);
    if (sc > 0) {
      const det = item.detail && item.detail.length
        ? ` | detail: ${item.detail.map((d) => fmtRef(d.file, d.startLine, d.endLine)).join(', ')}`
        : '';
      results.push({
        score: sc,
        kind: 'ID',
        label: item.id,
        ref: fmtRef(item.primary.file, item.primary.startLine, item.primary.endLine),
        info: `${item.summary}${det}`,
      });
    }
  }

  // Routes
  for (const r of idx.routes) {
    const full = `${r.method} ${r.url}`;
    const sc = Math.max(
      scoreMatch(full, `${r.controller} ${r.role} ${r.view}`, 1, isRouteQuery ? 180 : 100),
      scoreMatch(r.url, `${r.method} ${r.controller} ${r.role} ${r.view}`, 1, isRouteQuery ? 150 : 80)
    );
    if (sc > 0) {
      results.push({
        score: sc,
        kind: 'ROUTE',
        label: full,
        ref: fmtRef(r.file, r.startLine, r.endLine),
        info: `${r.controller} | role: ${r.role} | status: ${r.status}`,
      });
    }
  }

  // SQL tables
  for (const t of idx.tables) {
    const sc = scoreMatch(t.name, `${t.desc} table bang sql`, 2, 140);
    if (sc > 0) {
      const sddRef = t.sddStartLine ? ` | SDD: ${fmtRef(SDD_REL, t.sddStartLine, t.sddEndLine)}` : '';
      results.push({
        score: sc,
        kind: 'TABLE',
        label: t.name,
        ref: fmtRef(t.file, t.startLine, t.endLine),
        info: `Table #${t.index}${t.desc ? ` (${t.desc})` : ''}${sddRef}`,
      });
    }
  }

  // UML Types (classes / interfaces / enums)
  for (const ty of idx.types) {
    const sc = scoreMatch(ty.name, `${ty.kind} ${ty.file}`, 5, 130);
    if (sc > 0) {
      results.push({
        score: sc,
        kind: ty.kind.toUpperCase(),
        label: ty.name,
        ref: fmtRef(ty.file, ty.startLine, ty.endLine),
        info: `${ty.kind} in ${path.basename(ty.file)}`,
      });
    }
  }

  // UML diagrams (inline and standalone .puml)
  for (const u of idx.uml.inline) {
    const key = `${u.fig || ''} ${u.anchor || ''} t0${u.num}`.trim();
    const sc = Math.max(
      scoreMatch(u.fig || '', `${u.title} ${u.type}`, 6, 150),
      scoreMatch(u.anchor || '', `${u.title} ${u.type}`, 6, 150),
      scoreMatch(key, `${u.title} ${u.type} ${u.task} ${u.file}`, 6, 60)
    );
    if (sc > 0) {
      const figTxt = u.fig && u.figLine ? ` | SRS #${u.fig} (${fmtRef(SRS_REL, u.figLine, u.figLine)})` : '';
      results.push({
        score: sc,
        kind: 'UML',
        label: `#${u.num} ${u.anchor || u.task}`,
        ref: `${fmtRef(u.file, u.startLine, u.endLine)} (~${fmtTok(u.tokens)})`,
        info: `${u.title}${figTxt}`,
      });
    }
  }
  for (const p of idx.uml.pumlFiles) {
    const sc = scoreMatch(p.name, `${p.title} ${p.group} ${p.rel}`, 7, 100);
    if (sc > 0) {
      results.push({
        score: sc,
        kind: 'PUML',
        label: `${p.name}.puml`,
        ref: `${p.rel}:L1-${p.lineCount} (~${fmtTok(p.tokens)})`,
        info: p.title || p.group,
      });
    }
  }

  // UI Design directories & frame IDs
  for (const d of idx.designScreens) {
    const sc = Math.max(
      scoreMatch(d.dir, `${d.template} ${d.labels.join(' ')}`, 8, 120),
      d.frameIds.some((fid) => fid.toUpperCase() === qUpper) ? 1120 : 0
    );
    if (sc > 0) {
      const framePreview = d.labels.filter((l) => foldVi(l).includes(qFold)).slice(0, 3);
      const tail = framePreview.length ? ` | frames: ${framePreview.join(', ')}` : '';
      results.push({
        score: sc,
        kind: 'UI',
        label: d.dir,
        ref: `${d.rel}/ (${d.count} PNG)`,
        info: `tpl: ${d.template}${tail}`,
      });
    }
  }

  // Document Sections
  for (const s of idx.sections) {
    const key = s.anchor || s.title;
    const sc = Math.max(
      s.anchor ? scoreMatch(s.anchor, s.title, s.priority, 140) : 0,
      scoreMatch(s.title, `${s.role} ${s.file}`, s.priority, 40)
    );
    if (sc > 0) {
      results.push({
        score: sc,
        kind: 'SEC',
        label: `${s.role} H${s.level}`,
        ref: `${fmtRef(s.file, s.startLine, s.endLine)} (~${fmtTok(s.tokens)})`,
        info: truncate(s.title, 78),
      });
    }
  }

  // Deduplicate by kind+ref+label
  const seen = new Set();
  const dedup = [];
  results.sort((a, b) => b.score - a.score || a.ref.localeCompare(b.ref));
  for (const r of results) {
    const k = `${r.kind}|${r.label}|${r.ref}`;
    if (seen.has(k)) continue;
    seen.add(k);
    dedup.push(r);
  }

  const limit = showAll ? dedup.length : max;
  const shown = dedup.slice(0, limit);
  if (shown.length === 0) {
    console.log(`No matches for "${rawQuery}". Try shorter keywords, an ID (FR-09, PAY-BR03, ADR-06), route (/cart), table (VOUCHER), or class name.`);
    process.exit(0);
  }
  console.log(`Matches for "${rawQuery}" (${shown.length}/${dedup.length}):`);
  for (const r of shown) {
    console.log(`[${r.kind}] ${r.label} => ${r.ref} — ${r.info}`);
  }
}

// ---------- Entrypoint ----------

const [, , cmd, ...rest] = process.argv;
switch (cmd) {
  case 'build':
    cmdBuild();
    break;
  case 'check':
    cmdCheck();
    break;
  case 'lookup':
    cmdLookup(rest);
    break;
  case 'stats':
    cmdStats();
    break;
  default:
    console.error('Usage: node docs/index/docs-index.mjs <build|check|lookup|stats>');
    process.exit(1);
}
