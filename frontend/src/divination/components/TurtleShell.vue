<template>
  <svg class="turtle" viewBox="0 0 120 120" aria-hidden="true">
    <defs>
      <radialGradient id="shellGrad" cx="38%" cy="26%" r="76%">
        <stop offset="0" stop-color="#D9B87C" />
        <stop offset=".46" stop-color="#9C7440" />
        <stop offset="1" stop-color="#4A2F19" />
      </radialGradient>
      <linearGradient id="plateGrad" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#EACB99" />
        <stop offset=".52" stop-color="#AC8247" />
        <stop offset="1" stop-color="#775025" />
      </linearGradient>
      <polygon id="hb" points="0,-10 8.7,-5 8.7,5 0,10 -8.7,5 -8.7,-5" />
    </defs>
    <path d="M54 11q6-8 12 0" fill="none" stroke="#C9A96A" stroke-width="2.4" stroke-linecap="round" />
    <path d="M60 10C87 10 105 30 105 60C105 90 87 110 60 110C33 110 15 90 15 60C15 30 33 10 60 10Z" fill="url(#shellGrad)" stroke="#3E2614" stroke-width="3.2" />
    <ellipse cx="60" cy="60" rx="38" ry="43" fill="none" stroke="#E2C48E" stroke-width="1.1" opacity=".42" />
    <g fill="url(#plateGrad)" stroke="#3F2714" stroke-width="1.5" stroke-linejoin="round">
      <use href="#hb" x="60" y="29" /><use href="#hb" x="60" y="49" /><use href="#hb" x="60" y="69" /><use href="#hb" x="60" y="89" />
      <use href="#hb" x="41.3" y="39" /><use href="#hb" x="41.3" y="59" /><use href="#hb" x="41.3" y="79" />
      <use href="#hb" x="78.7" y="39" /><use href="#hb" x="78.7" y="59" /><use href="#hb" x="78.7" y="79" />
    </g>
    <g stroke="#3F2714" stroke-width="1.2" opacity=".6" stroke-linecap="round">
      <path d="M25 44L34 39M22 60H32M25 76L34 81M95 44L86 39M98 60H88M95 76L86 81" />
      <path d="M44 17L48 26M60 14V23M76 17L72 26M44 103L48 94M60 106V97M76 103L72 94" />
    </g>
    <g stroke="#A83232" stroke-width="1.7" fill="none" stroke-linecap="round" opacity=".92">
      <path d="M56 44l5 7-3 5 4 6" />
      <path d="M64 66l-4 6 3 5" />
    </g>
    <ellipse cx="43" cy="30" rx="17" ry="9" fill="#FFF6DC" opacity=".2" transform="rotate(-28 43 30)" />
    <circle cx="70" cy="84" r="3" fill="#FFF1CC" opacity=".16" />
  </svg>
</template>
