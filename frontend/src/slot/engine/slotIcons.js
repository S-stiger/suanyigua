// 8 种街机符号内联 SVG，来自交互原型。
/* ---------- SVG 符号（纯内联，无外部资源） ---------- */
export function iconSVG(kind){
  const s = (inner)=>`<svg class="ico" viewBox="0 0 40 40" xmlns="http://www.w3.org/2000/svg">${inner}</svg>`;
  switch(kind){
    case 'apple': return s(`<path d="M20 12C12 6 3 12 3 22c0 9 6 16 11 16 2 0 3-1 6-1s4 1 6 1c5 0 11-7 11-16 0-10-9-16-17-10z" fill="#E03232" stroke="#861A1A" stroke-width="2"/>
      <path d="M8 18c1-5 5-7 8-7-3 2-5 5-5 9 0 5 2 9 5 12-5-2-8-8-8-14z" fill="#FF8A7A" opacity=".8"/>
      <path d="M20 12c0-5 2-8 5-9" stroke="#6B3A1E" stroke-width="2.6" fill="none" stroke-linecap="round"/>
      <path d="M22 8c2-5 7-6 11-4-1 5-6 7-11 4z" fill="#5FA83F" stroke="#356E22" stroke-width="1"/>`);
    case 'orange': return s(`<circle cx="20" cy="22" r="16" fill="#FF9021" stroke="#A34C08" stroke-width="2"/>
      <path d="M20 6v32M6 22h28M10 12l20 20M30 12L10 32" stroke="#E8730F" stroke-width="1.1" opacity=".85"/>
      <path d="M11 15c2-4 5-6 9-6-3 2-5 4-6 8-1 3-2 3-3 2z" fill="#FFD9A0" opacity=".85"/>
      <path d="M20 7c0-3 2-5 5-6" stroke="#6B3A1E" stroke-width="2.4" fill="none" stroke-linecap="round"/>
      <path d="M22 7c2-4 7-5 10-2-2 4-6 5-10 2z" fill="#5FA83F" stroke="#356E22" stroke-width="1"/>`);
    case 'grape': return s(`<path d="M20 10c0-4 2-6 5-7" stroke="#6B3A1E" stroke-width="2.4" fill="none" stroke-linecap="round"/>
      <path d="M22 8c2-4 7-5 10-2-2 4-6 5-10 2z" fill="#5FA83F" stroke="#356E22" stroke-width="1"/>
      <g fill="#9B4FC4" stroke="#5E2C82" stroke-width="1.4">
      <circle cx="20" cy="14" r="5.3"/><circle cx="13" cy="19" r="5.3"/><circle cx="27" cy="19" r="5.3"/>
      <circle cx="20" cy="23" r="5.3"/><circle cx="10" cy="27" r="4.8"/><circle cx="30" cy="27" r="4.8"/>
      <circle cx="16" cy="31" r="4.8"/><circle cx="24" cy="31" r="4.8"/><circle cx="20" cy="36" r="3.8"/></g>
      <g fill="#DDB4F0" opacity=".8"><circle cx="17.5" cy="12.5" r="1.7"/><circle cx="11" cy="17.5" r="1.6"/><circle cx="25" cy="17.5" r="1.6"/><circle cx="17.5" cy="21.5" r="1.6"/></g>`);
    case 'bell': return s(`<path d="M20 6c-2 0-3 1.6-3 3.4 0 1.3.7 2.4.7 3.4-6 2-10 7-10 14 0 1.5-.4 3-1.4 4.6h27.4c-1-1.6-1.4-3.1-1.4-4.6 0-7-4-12-10-14 0-1 .7-2.1.7-3.4C23 7.6 22 6 20 6z" fill="#F5C53F" stroke="#946910" stroke-width="2"/>
      <path d="M20 6V4" stroke="#946910" stroke-width="2"/><circle cx="20" cy="35.5" r="3.2" fill="#C98A15" stroke="#946910" stroke-width="1.3"/>
      <path d="M12 27c1 2 15 2 16 0" stroke="#FFF0AE" stroke-width="1.8" fill="none"/>
      <path d="M13 18c1-4 3-6 5-7-2 3-3 5-3 9-1 3-2 3-2 2z" fill="#FFF6CF" opacity=".8"/>`);
    case 'watermelon': return s(`<path d="M4 9h32L20 37z" fill="#3F9B4A" stroke="#225F2B" stroke-width="2"/>
      <path d="M8 11h24L20 32z" fill="#F5F1E1"/>
      <path d="M10.5 12.5h19L20 29z" fill="#E33A3A"/>
      <path d="M9 11l4 3.5M20 11v4M31 11l-4 3.5" stroke="#225F2B" stroke-width="1.5" opacity=".6"/>
      <g fill="#2E1E18"><ellipse cx="16.5" cy="19" rx="1.2" ry="1.9"/><ellipse cx="23.5" cy="19" rx="1.2" ry="1.9"/><ellipse cx="20" cy="24.5" rx="1.2" ry="1.9"/></g>
      <path d="M11 12.5h18" stroke="#FFF6E8" stroke-width="1" opacity=".5"/>`);
    case 'star': return s(`<g stroke="#A5721A" stroke-width="1.6" stroke-linejoin="round">
      <path d="M13 4l3 6.4 7 1-5 4.8 1.3 6.8L13 19.6 6.7 23l1.3-6.8-5-4.8 7-1z" fill="#FFD044"/>
      <path d="M27 16l2.6 5.6 6.1.8-4.5 4.3 1.2 6.1-5.4-3-5.4 3 1.2-6.1-4.5-4.3 6.1-.8z" fill="#FFC224"/></g>
      <path d="M12 7l1.5 3.2 3 .4-2.2 2.1" stroke="#FFF4C0" stroke-width="1.3" fill="none" opacity=".9"/>`);
    case 'seven': return s(`<text x="20" y="30" text-anchor="middle" font-family="Georgia,serif" font-size="31" font-weight="bold" fill="#E02828" stroke="#7C1010" stroke-width="3.4" paint-order="stroke" font-style="italic">77</text>
      <text x="19" y="29" text-anchor="middle" font-family="Georgia,serif" font-size="31" font-weight="bold" fill="#FF9A6A" opacity=".55" font-style="italic">77</text>
      <path d="M8 34h24" stroke="#E02828" stroke-width="2" stroke-linecap="round"/>`);
    case 'bar': return s(`<rect x="3" y="11" width="34" height="18" rx="4" fill="#202020" stroke="#C6A24A" stroke-width="2"/>
      <rect x="5.5" y="13.5" width="29" height="13" rx="2.5" fill="none" stroke="#E8CE86" stroke-width="1"/>
      <text x="20" y="24" text-anchor="middle" font-family="Georgia,serif" font-size="12" font-weight="bold" letter-spacing="1.2" fill="#F7E9B8">BAR</text>
      <path d="M6 13h28" stroke="#FFF6D8" stroke-width=".9" opacity=".35"/>`);
    case 'lucky': return s(`<circle cx="20" cy="20" r="17" fill="#A83232" stroke="#F0D68A" stroke-width="2.2"/>
      <circle cx="20" cy="20" r="13.5" fill="none" stroke="#F0D68A" stroke-width=".8" stroke-dasharray="2 2.4"/>
      <path d="M20 8l2.7 5.7 6.2.8-4.5 4.4 1.1 6.2L20 22l-5.5 3.1 1.1-6.2-4.5-4.4 6.2-.8z" fill="#FFE9A8" stroke="#C8982E" stroke-width=".9"/>
      <text x="20" y="35" text-anchor="middle" font-family="Georgia,serif" font-size="6.4" font-weight="bold" letter-spacing=".6" fill="#FFE9A8">LUCKY</text>`);
    default: return '';
  }
}
export function hubIcon(kind){ return iconSVG(kind).replace('class="ico"', 'style="width:100%;height:100%"'); }

