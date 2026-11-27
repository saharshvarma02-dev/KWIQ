import { useEffect } from 'react'

/** Fades/slides in any `.reveal` element as it scrolls into view. No dependencies; honours prefers-reduced-motion. */
export function useReveal(deps: unknown[]) {
  useEffect(() => {
    const els = Array.from(document.querySelectorAll<HTMLElement>('.reveal:not(.in)'))
    if (!els.length) return
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches || !('IntersectionObserver' in window)) {
      els.forEach(e => e.classList.add('in')); return
    }
    const io = new IntersectionObserver(entries => {
      entries.filter(e => e.isIntersecting).forEach((e, i) => {
        const t = e.target as HTMLElement
        t.style.transitionDelay = `${Math.min(i, 6) * 70}ms`
        t.classList.add('in'); io.unobserve(t)
        setTimeout(() => { t.style.transitionDelay = '' }, 1000)
      })
    }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' })
    els.forEach(e => io.observe(e))
    return () => io.disconnect()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)
}
