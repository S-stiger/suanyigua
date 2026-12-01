<template>
  <svg class="home-logo" viewBox="0 0 160 160" aria-hidden="true">
    <defs>
      <g id="yangLine"><rect x="-9" y="0" width="18" height="2.4" rx="1.2" fill="#5A4426" /></g>
      <g id="yinLine"><rect x="-9" y="0" width="7.5" height="2.4" rx="1.2" fill="#5A4426" /><rect x="1.5" y="0" width="7.5" height="2.4" rx="1.2" fill="#5A4426" /></g>
    </defs>
    <circle cx="80" cy="80" r="74" fill="none" stroke="#C9B896" stroke-width="1" />
    <circle cx="80" cy="80" r="60" fill="none" stroke="#D8C9A8" stroke-width=".8" />
    <g class="bagua-ring">
      <g transform="translate(80 14)"><use href="#yangLine" y="-7" /><use href="#yangLine" y="-1" /><use href="#yangLine" y="5" /></g>
      <g transform="rotate(45 80 80) translate(80 14)"><use href="#yinLine" y="-7" /><use href="#yangLine" y="-1" /><use href="#yangLine" y="5" /></g>
      <g transform="rotate(90 80 80) translate(80 14)"><use href="#yangLine" y="-7" /><use href="#yinLine" y="-1" /><use href="#yangLine" y="5" /></g>
      <g transform="rotate(135 80 80) translate(80 14)"><use href="#yinLine" y="-7" /><use href="#yinLine" y="-1" /><use href="#yangLine" y="5" /></g>
      <g transform="rotate(180 80 80) translate(80 14)"><use href="#yinLine" y="-7" /><use href="#yinLine" y="-1" /><use href="#yinLine" y="5" /></g>
      <g transform="rotate(225 80 80) translate(80 14)"><use href="#yangLine" y="-7" /><use href="#yinLine" y="-1" /><use href="#yinLine" y="5" /></g>
      <g transform="rotate(270 80 80) translate(80 14)"><use href="#yinLine" y="-7" /><use href="#yangLine" y="-1" /><use href="#yinLine" y="5" /></g>
      <g transform="rotate(315 80 80) translate(80 14)"><use href="#yangLine" y="-7" /><use href="#yangLine" y="-1" /><use href="#yinLine" y="5" /></g>
    </g>
    <circle cx="80" cy="80" r="46" fill="#F7F4ED" stroke="#8C6A44" stroke-width="1.2" />
    <path d="M80 34 A46 46 0 0 1 80 126 A23 23 0 0 1 80 80 A23 23 0 0 0 80 34 Z" fill="#2B2B2B" />
    <!-- 上眼落在白鱼区故为黑，下眼落在黑鱼区故为白 -->
    <circle cx="80" cy="57" r="7" fill="#2B2B2B" />
    <circle cx="80" cy="103" r="7" fill="#F7F4ED" />
  </svg>
</template>
