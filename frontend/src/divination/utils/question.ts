/**
 * 提问校验只拦下卦象完全无法回应的具体数字类问题。
 * 胎儿性别、疾病诊断等问题允许提问，但会在解读时明确边界并给出文化视角参考。
 */
const BAD_WORDS = ['彩票号码', '中奖号码', '股票代码', '包治百病', '包治'];

export function validateQuestion(raw: string): string {
  const q = raw.trim();
  if (q.length < 10) return '请写得更具体一点（至少 10 个字）';
  if (BAD_WORDS.some((w) => q.includes(w))) {
    return '这类具体问题不适合用卦象参考，换个可以自主选择的问题试试';
  }
  return '';
}
