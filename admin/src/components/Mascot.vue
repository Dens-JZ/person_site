<script setup lang="ts">
/** 登录页桌面小伙伴：纯 SVG，自带漂浮 / 眨眼 / 挥手 / 咖啡蒸汽等动效 */
</script>

<template>
  <svg class="mascot" viewBox="0 0 460 430" role="img" aria-label="正在敲代码的卡通桌面小伙伴">
    <!-- 地面阴影 -->
    <ellipse class="shadow" cx="230" cy="406" rx="150" ry="12" fill="#e8edf6" />

    <g class="float">
      <!-- 闪光 -->
      <g class="sparkle" fill="#f3c27a">
        <path d="M104 126 l3 7 7 3 -7 3 -3 7 -3 -7 -7 -3 7 -3 z" />
      </g>
      <g class="sparkle" fill="#a9bcf3" style="animation-delay: 1.1s">
        <path d="M372 118 l2.4 5.6 5.6 2.4 -5.6 2.4 -2.4 5.6 -2.4 -5.6 -5.6 -2.4 5.6 -2.4 z" />
      </g>
      <g class="sparkle" fill="#a9bcf3" style="animation-delay: 2s">
        <path d="M84 236 l2 4.6 4.6 2 -4.6 2 -2 4.6 -2 -4.6 -4.6 -2 4.6 -2 z" />
      </g>
      <g class="sparkle" fill="#f3c27a" style="animation-delay: 0.6s">
        <path d="M392 250 l2 4.6 4.6 2 -4.6 2 -2 4.6 -2 -4.6 -4.6 -2 4.6 -2 z" />
      </g>

      <!-- 植物 -->
      <g class="plant">
        <path d="M99 288 C98 268 88 254 74 246 C78 264 86 278 99 288Z" fill="#63c493" />
        <path d="M99 288 C100 264 112 250 128 244 C124 264 114 278 99 288Z" fill="#4fae7f" />
        <path d="M99 288 C102 270 100 254 95 242 C89 258 91 274 99 288Z" fill="#7bd3a8" />
        <path d="M82 290 h34 l-5 28 h-24 Z" fill="#f0b48b" />
        <rect x="78" y="284" width="42" height="9" rx="4.5" fill="#e5a276" />
      </g>

      <!-- 咖啡 -->
      <g class="coffee">
        <rect x="330" y="288" width="28" height="27" rx="7" fill="#ffffff" stroke="#d7dfeb" stroke-width="3" />
        <path d="M358 296 q11 4 0 13" fill="none" stroke="#d7dfeb" stroke-width="3.5" stroke-linecap="round" />
        <path class="steam" d="M340 281 q-5 -7 1 -13" fill="none" stroke="#c6d1e3" stroke-width="3" stroke-linecap="round" />
        <path class="steam" style="animation-delay: 1.3s" d="M350 281 q5 -7 -1 -13" fill="none" stroke="#c6d1e3" stroke-width="3" stroke-linecap="round" />
      </g>

      <!-- 桌面 -->
      <rect x="52" y="310" width="356" height="18" rx="9" fill="#f0e7d9" />
      <rect x="52" y="324" width="356" height="7" rx="3.5" fill="#e3d6c4" />
      <rect x="88" y="331" width="16" height="64" rx="8" fill="#e8dccb" />
      <rect x="356" y="331" width="16" height="64" rx="8" fill="#e8dccb" />

      <!-- 身体 -->
      <path d="M162 252 C162 231 186 220 225 220 C264 220 288 231 288 252 L296 322 L154 322 Z" fill="#5b6cff" />
      <path d="M196 228 Q225 248 254 228" fill="none" stroke="#4a58e0" stroke-width="8" stroke-linecap="round" />
      <path d="M210 240 l-2 18" fill="none" stroke="#dfe4ff" stroke-width="4" stroke-linecap="round" />
      <path d="M240 240 l2 18" fill="none" stroke="#dfe4ff" stroke-width="4" stroke-linecap="round" />
      <circle cx="208" cy="260" r="3" fill="#dfe4ff" />
      <circle cx="242" cy="260" r="3" fill="#dfe4ff" />

      <!-- 左手臂（搭在桌上） -->
      <path d="M172 258 C156 274 148 290 150 304" fill="none" stroke="#5b6cff" stroke-width="24" stroke-linecap="round" />
      <circle cx="150" cy="308" r="12" fill="#ffd9b8" />

      <!-- 右手臂（挥手） -->
      <g class="arm">
        <path d="M280 258 C310 248 328 228 336 206" fill="none" stroke="#5b6cff" stroke-width="24" stroke-linecap="round" />
        <circle cx="340" cy="198" r="13" fill="#ffd9b8" />
      </g>

      <!-- 脖子 -->
      <rect x="211" y="210" width="28" height="24" rx="9" fill="#ffd9b8" />

      <!-- 头 -->
      <circle cx="225" cy="168" r="62" fill="#ffd9b8" />

      <!-- 头发 -->
      <path
        d="M163 168 C160 118 186 94 225 94 C264 94 290 118 287 168 C282 148 274 138 262 133 C250 149 232 155 212 151 C196 148 182 153 174 168 Z"
        fill="#33405a"
      />

      <!-- 耳机 -->
      <path d="M158 160 C154 104 186 78 225 78 C264 78 296 104 292 160" fill="none" stroke="#3f4b63" stroke-width="10" stroke-linecap="round" />
      <rect x="141" y="150" width="27" height="47" rx="13.5" fill="#4a58e0" />
      <rect x="292" y="150" width="27" height="47" rx="13.5" fill="#4a58e0" />
      <rect x="148" y="160" width="9" height="27" rx="4.5" fill="#8b97ff" />
      <rect x="299" y="160" width="9" height="27" rx="4.5" fill="#8b97ff" />

      <!-- 五官 -->
      <path d="M196 158 q8 -5 16 0" fill="none" stroke="#33405a" stroke-width="4" stroke-linecap="round" />
      <path d="M238 158 q8 -5 16 0" fill="none" stroke="#33405a" stroke-width="4" stroke-linecap="round" />
      <g class="eyes">
        <ellipse cx="202" cy="177" rx="5.5" ry="7.5" fill="#33405a" />
        <ellipse cx="248" cy="177" rx="5.5" ry="7.5" fill="#33405a" />
        <circle cx="200" cy="174" r="1.6" fill="#ffffff" />
        <circle cx="246" cy="174" r="1.6" fill="#ffffff" />
      </g>
      <circle cx="184" cy="195" r="9" fill="#ffb39b" opacity="0.55" />
      <circle cx="266" cy="195" r="9" fill="#ffb39b" opacity="0.55" />
      <path d="M213 198 Q225 209 237 198" fill="none" stroke="#33405a" stroke-width="4" stroke-linecap="round" />

      <!-- 笔记本 -->
      <rect x="158" y="246" width="134" height="64" rx="9" fill="#f8fbff" stroke="#c8d4e6" stroke-width="3" />
      <rect x="170" y="258" width="36" height="5" rx="2.5" fill="#a9bcd8" />
      <rect x="170" y="270" width="64" height="5" rx="2.5" fill="#a9bcd8" />
      <rect x="170" y="282" width="48" height="5" rx="2.5" fill="#a9bcd8" />
      <rect x="170" y="294" width="28" height="5" rx="2.5" fill="#7c8cff" />
      <path d="M148 306 h154 l10 13 H138 Z" fill="#d7e1f0" />
      <rect x="214" y="302" width="22" height="6" rx="3" fill="#b9c6da" />
    </g>
  </svg>
</template>

<style scoped>
.mascot {
  width: 100%;
  height: auto;
  display: block;
  overflow: visible;
}

.float {
  animation: mascot-float 4.6s ease-in-out infinite;
}

@keyframes mascot-float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-7px); }
}

.shadow {
  transform-box: fill-box;
  transform-origin: center;
  animation: shadow-breathe 4.6s ease-in-out infinite;
}

@keyframes shadow-breathe {
  0%, 100% { transform: scaleX(1); opacity: 0.8; }
  50% { transform: scaleX(0.92); opacity: 0.55; }
}

.eyes {
  transform-box: fill-box;
  transform-origin: center;
  animation: blink 5.4s infinite;
}

@keyframes blink {
  0%, 91%, 100% { transform: scaleY(1); }
  94% { transform: scaleY(0.08); }
}

.arm {
  transform-box: view-box;
  transform-origin: 280px 258px;
  animation: wave 3s ease-in-out infinite;
}

@keyframes wave {
  0%, 100% { transform: rotate(0deg); }
  25% { transform: rotate(-9deg); }
  50% { transform: rotate(4deg); }
  75% { transform: rotate(-6deg); }
}

.plant {
  transform-box: fill-box;
  transform-origin: center bottom;
  animation: sway 5.4s ease-in-out infinite;
}

@keyframes sway {
  0%, 100% { transform: rotate(-1.5deg); }
  50% { transform: rotate(2deg); }
}

.steam {
  opacity: 0;
  animation: steam-rise 3.2s ease-out infinite;
}

@keyframes steam-rise {
  0% { opacity: 0; transform: translateY(4px); }
  30% { opacity: 0.9; }
  100% { opacity: 0; transform: translateY(-13px); }
}

.sparkle {
  transform-box: fill-box;
  transform-origin: center;
  animation: twinkle 3.4s ease-in-out infinite;
}

@keyframes twinkle {
  0%, 100% { opacity: 0.25; transform: scale(0.8); }
  50% { opacity: 1; transform: scale(1.1); }
}
</style>
