// comfyui-WYGZT · ComfyUI 界面「相册」按钮
//
// 由插件 __init__.py 的 WEB_DIRECTORY = "./js" 加载（与 web/ 相册静态目录无关，
// 本目录只放 ComfyUI 前端扩展文件）。点击在新标签页打开同源 /gallery。
//
// 挂载策略（多重兜底，只出现一个可见按钮）：
//   1. 官方扩展点 actionBarButtons —— 新版前端顶栏动作区按钮（图标 + 「相册」文字）。
//   2. 官方扩展点 commands + menuCommands —— 顶栏 Extensions 菜单里的「相册」项，
//      同时让命令可被快捷键/命令面板引用。这一层与可见按钮并存，不算重复。
//   3. DOM 注入兜底 —— 若 1 未被当前前端版本支持（等一小段时间仍检测不到官方按钮），
//      把自绘按钮注入顶栏容器；顶栏容器也找不到时退化为右上角悬浮按钮。
//      一旦检测到官方按钮出现，自绘按钮立即移除，避免两个「相册」并排。
//
// 不引入外部资源、不发任何额外请求；样式只用 ComfyUI 主题 CSS 变量 + 中性兜底色。

import { app } from "../../scripts/app.js";

const COMMAND_ID = "comfyui-WYGZT.openGallery";
const BUTTON_ID = "wygzt-gallery-button";
const STYLE_ID = "wygzt-gallery-button-style";
const LABEL = "相册";
const TOOLTIP = "打开相册（新标签页）";

// 等官方 actionBarButtons 渲染的宽限期：setup() 时顶栏可能还没挂完，
// 太早注入自绘按钮会和官方按钮短暂并排；1.5s 足够 Vue 完成首帧渲染。
const OFFICIAL_GRACE_MS = 1500;
// 顶栏容器一直找不到时，多久后改用悬浮按钮（期间持续重试找顶栏）。
const FLOATING_AFTER_MS = 8000;

function openGallery() {
  window.open("/gallery", "_blank", "noopener");
}

// ---------------------------------------------------------------------------
// DOM 注入兜底
// ---------------------------------------------------------------------------

// 顶栏容器候选（按优先序）。新版前端的语义类名 + 旧版菜单容器；
// 都不命中时再看 app.ui.menu（旧版 API），最后悬浮。
const TOPBAR_SELECTORS = [
  { selector: ".comfyui-menu-right", position: "prepend" },
  { selector: ".comfyui-menu-top", position: "append" },
  { selector: ".comfyui-menu", position: "append" },
  { selector: ".comfy-menu", position: "append" },
];

let startedAt = 0;
let observer = null;
let checkScheduled = false;
let officialButton = null; // 缓存检测到的官方按钮元素，避免每次全量扫描

function isVisible(el) {
  return !!el && el.isConnected && el.getClientRects().length > 0;
}

function findTopbarMount() {
  for (const { selector, position } of TOPBAR_SELECTORS) {
    const el = document.querySelector(selector);
    if (isVisible(el)) return { el, position };
  }
  // 旧版前端：app.ui.menu 是菜单对象，其 element 为菜单 DOM（新版可能不存在，守卫类型）。
  const menuEl = app?.ui?.menu?.element;
  if (menuEl instanceof Element && isVisible(menuEl)) {
    return { el: menuEl, position: "append" };
  }
  return null;
}

// 官方 actionBarButtons 渲染出的按钮：文字恰为「相册」，或 title/aria-label 带我们的 tooltip。
// 排除自绘按钮、菜单项（Extensions 菜单展开时也有「相册」项，那不是顶栏按钮）和对话框内元素。
function findOfficialButton() {
  if (officialButton && officialButton.isConnected) return officialButton;
  officialButton = null;
  const candidates = document.querySelectorAll('button, [role="button"]');
  for (const el of candidates) {
    if (el.id === BUTTON_ID) continue;
    if (el.closest('[role="menu"], [role="listbox"], [role="dialog"]')) continue;
    const text = (el.textContent || "").trim();
    const hint = `${el.getAttribute("title") || ""} ${el.getAttribute("aria-label") || ""}`;
    if (text === LABEL || hint.includes(TOOLTIP)) {
      officialButton = el;
      return el;
    }
  }
  return null;
}

function ensureStyle() {
  if (document.getElementById(STYLE_ID)) return;
  const style = document.createElement("style");
  style.id = STYLE_ID;
  style.textContent = `
    #${BUTTON_ID} {
      align-self: center;
      flex: 0 0 auto;
      margin: 0 4px;
      padding: 4px 12px;
      font: inherit;
      font-size: 13px;
      line-height: 1.4;
      white-space: nowrap;
      cursor: pointer;
      color: var(--fg-color, var(--foreground, inherit));
      background: var(--comfy-menu-bg, var(--background, transparent));
      border: 1px solid var(--border-color, var(--border, rgba(127, 127, 127, 0.45)));
      border-radius: 6px;
    }
    #${BUTTON_ID}:hover { filter: brightness(1.18); }
    #${BUTTON_ID}:focus-visible {
      outline: 2px solid var(--border-color, rgba(127, 127, 127, 0.8));
      outline-offset: 1px;
    }
    #${BUTTON_ID}.wygzt-floating {
      position: fixed;
      top: 56px;
      right: 12px;
      z-index: 9999;
      margin: 0;
      box-shadow: 0 2px 10px rgba(0, 0, 0, 0.35);
    }
  `;
  document.head.appendChild(style);
}

function createButton() {
  const button = document.createElement("button");
  button.id = BUTTON_ID;
  button.type = "button";
  button.textContent = LABEL;
  button.title = TOOLTIP;
  button.setAttribute("aria-label", TOOLTIP);
  button.addEventListener("click", (event) => {
    event.preventDefault();
    openGallery();
  });
  return button;
}

// 幂等：保证「官方按钮」与「自绘按钮」至多一个可见；自绘按钮被前端重渲染清掉时补回，
// 悬浮状态下顶栏容器出现时迁回顶栏。
function ensureButton() {
  const own = document.getElementById(BUTTON_ID);

  if (findOfficialButton()) {
    if (own) own.remove();
    return;
  }

  const mount = findTopbarMount();
  if (own && own.isConnected) {
    // 已在顶栏里就别动；悬浮中且顶栏出现了则迁过去。
    if (own.classList.contains("wygzt-floating") && mount) {
      own.classList.remove("wygzt-floating");
      if (mount.position === "prepend") mount.el.prepend(own);
      else mount.el.appendChild(own);
    }
    return;
  }

  // 还没到宽限期：先等官方按钮渲染，避免双按钮闪现。
  if (Date.now() - startedAt < OFFICIAL_GRACE_MS) return;

  if (!mount && Date.now() - startedAt < FLOATING_AFTER_MS) return; // 继续等顶栏

  ensureStyle();
  const button = createButton();
  if (mount) {
    if (mount.position === "prepend") mount.el.prepend(button);
    else mount.el.appendChild(button);
  } else {
    button.classList.add("wygzt-floating");
    document.body.appendChild(button);
  }
}

function scheduleCheck() {
  if (checkScheduled) return;
  checkScheduled = true;
  // 节流：顶栏/画布区域 DOM 变动频繁，合并到 300ms 一次的廉价检查。
  setTimeout(() => {
    checkScheduled = false;
    ensureButton();
  }, 300);
}

function startDomFallback() {
  if (observer) return; // setup 只应跑一次，防重复注入的第二道闸
  startedAt = Date.now();

  ensureButton();
  // 宽限期与悬浮时点各补查一次（无 DOM 变动时 MutationObserver 不会触发）。
  setTimeout(ensureButton, OFFICIAL_GRACE_MS + 50);
  setTimeout(ensureButton, FLOATING_AFTER_MS + 50);

  if (typeof MutationObserver === "function" && document.body) {
    observer = new MutationObserver(scheduleCheck);
    observer.observe(document.body, { childList: true, subtree: true });
  }
}

// ---------------------------------------------------------------------------
// 扩展注册
// ---------------------------------------------------------------------------

app.registerExtension({
  name: "comfyui-WYGZT.galleryButton",

  // 官方命令（可绑快捷键 / 命令面板调用）
  commands: [
    {
      id: COMMAND_ID,
      label: LABEL,
      function: openGallery,
    },
  ],

  // 官方顶栏菜单：Extensions 菜单下的「相册」
  menuCommands: [
    {
      path: ["Extensions"],
      commands: [COMMAND_ID],
    },
  ],

  // 官方顶栏动作区按钮（新版前端）；不支持此字段的旧版会忽略它，
  // 由 setup() 里的 DOM 兜底补上可见按钮。图标用 PrimeIcons 类名，
  // 即使图标字体缺失，桌面端仍显示「相册」文字可点。
  actionBarButtons: [
    {
      icon: "pi pi-images",
      label: LABEL,
      tooltip: TOOLTIP,
      onClick: openGallery,
    },
  ],

  setup() {
    startDomFallback();
  },
});
