/**
 * html2pdf.js 类型声明（该包未自带 types）。
 * 仅声明本项目实际用到的 API：set() / from() / save()。
 */
declare module 'html2pdf.js' {
  interface Html2PdfOptions {
    margin?: number | number[]
    filename?: string
    image?: { type?: string; quality?: number }
    html2canvas?: { scale?: number; useCORS?: boolean; backgroundColor?: string }
    jsPDF?: { unit?: string; format?: string; orientation?: string }
    pagebreak?: { mode?: string | string[] }
  }

  interface Html2PdfWorker {
    set(options: Html2PdfOptions): Html2PdfWorker
    from(element: HTMLElement): Html2PdfWorker
    save(): Promise<void>
  }

  const html2pdf: () => Html2PdfWorker
  export default html2pdf
}
