<script setup lang="ts">
withDefaults(defineProps<{ type?: 'honor' | 'cert'; size?: 'sm' | 'lg' }>(), {
  type: 'honor',
  size: 'sm',
})
</script>

<template>
  <span class="cert-thumb" :class="[type, size]">
    <span class="ct-ribbon" />
    <span class="ct-emblem" />
    <span class="ct-line l1" />
    <span class="ct-line l2" />
    <span class="ct-line l3" />
    <span class="ct-line l4" />
    <span class="ct-seal">★</span>
  </span>
</template>

<style scoped>
.cert-thumb {
  position: relative;
  display: block;
  width: 100%;
  height: 100%;
  border-radius: 8px;
  padding: 8px;
  background: linear-gradient(160deg, #fffdf5, #fdf6e5);
  border: 1px solid #ece1c8;
  box-shadow: 0 6px 16px rgba(120, 80, 20, 0.1);
  transform: rotate(-2deg);
  transition: transform 0.38s cubic-bezier(0.22, 0.61, 0.36, 1), box-shadow 0.38s;
}

.cert-thumb.cert {
  background: linear-gradient(160deg, #f9fcff, #edf5ff);
  border-color: #dbe8fa;
  box-shadow: 0 6px 16px rgba(30, 90, 180, 0.1);
}

.cert-thumb::before {
  content: '';
  position: absolute;
  inset: 4px;
  border: 1px solid rgba(180, 83, 9, 0.16);
  border-radius: 5px;
}

.cert-thumb.cert::before {
  border-color: rgba(37, 99, 235, 0.16);
}

.ct-emblem {
  position: absolute;
  left: 50%;
  top: 12%;
  transform: translateX(-50%);
  width: 20%;
  height: 7%;
  border-radius: 2px;
  background: #d97706;
  opacity: 0.42;
}

.cert-thumb.cert .ct-emblem {
  background: #2563eb;
}

.ct-line {
  position: absolute;
  left: 15%;
  height: 3px;
  border-radius: 2px;
  background: #ddd2ba;
}

.cert-thumb.cert .ct-line {
  background: #cfdff4;
}

.ct-line.l1 { top: 30%; width: 54%; }
.ct-line.l2 { top: 42%; width: 38%; }
.ct-line.l3 { top: 54%; width: 46%; }
.ct-line.l4 { top: 78%; width: 28%; height: 2px; opacity: 0.7; }

.ct-seal {
  position: absolute;
  right: 9%;
  bottom: 12%;
  width: 23%;
  aspect-ratio: 1;
  border-radius: 50%;
  border: 1.5px solid rgba(220, 38, 38, 0.5);
  color: rgba(220, 38, 38, 0.65);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 9px;
}

.cert-thumb.cert .ct-seal {
  border-color: rgba(37, 99, 235, 0.45);
  color: rgba(37, 99, 235, 0.6);
}

.ct-ribbon {
  position: absolute;
  right: 12%;
  top: -1px;
  width: 10px;
  height: 16px;
  background: #dc2626;
  clip-path: polygon(0 0, 100% 0, 100% 100%, 50% 74%, 0 100%);
  opacity: 0.75;
}

.cert-thumb.cert .ct-ribbon {
  display: none;
}

/* 网格 / 大图场景 */
.cert-thumb.lg {
  padding: 10px;
  border-radius: 10px;
}

.cert-thumb.lg .ct-line {
  height: 4px;
}

.cert-thumb.lg .ct-seal {
  font-size: 13px;
  border-width: 2px;
}

.cert-thumb.lg .ct-ribbon {
  width: 12px;
  height: 20px;
}
</style>
