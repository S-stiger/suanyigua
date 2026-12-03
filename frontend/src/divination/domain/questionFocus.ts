import { HEX_DATA } from '../data/hexagrams';
import type { Interpretation } from './interpretation';

/** 问事类别：解读视角由用户的问题决定，卦爻辞仍由起卦结果决定 */
export type TopicKey =
  | 'career'
  | 'love'
  | 'wealth'
  | 'health'
  | 'study'
  | 'travel'
  | 'family'
  | 'baby'
  | 'legal'
  | 'decision';

/** 需要明确边界的问题类型 */
export type BoundaryKey = 'gender' | 'medical' | 'number' | null;

interface Topic {
  label: string;
  keywords: readonly string[];
  lens: string;
  /** 有取用爻辞时，把爻的提示落到具体事上 */
  applyTip: (tip: string) => string;
  /** 无取用爻辞时（0/3 爻动），把行动参考落到具体事上 */
  applyAction: (action: string) => string;
  reflection: string;
}

const TOPICS: Readonly<Record<TopicKey, Topic>> = {
  career: {
    label: '事业',
    keywords: ['工作', '事业', '升职', '跳槽', '离职', '辞职', '求职', '面试', 'offer', '项目', '老板', '领导', '同事', '创业', '调动', '转正', '考核', '编制', '岗位'],
    lens: '进退回旋的时机与分寸，而不是一纸结果承诺。',
    applyTip: (tip) => `放到求职、升迁或项目推进上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到求职、升迁或项目推进上，卦象的行动参考是：${action}`,
    reflection: '若只能先做一步，哪一步最符合这个分寸？',
  },
  love: {
    label: '感情',
    keywords: ['感情', '恋爱', '对象', '男朋友', '女朋友', '男友', '女友', '喜欢', '暗恋', '分手', '复合', '结婚', '婚姻', '离婚', '相亲', '桃花', '伴侣', '老公', '老婆', '相处'],
    lens: '双方的位置、节奏和沟通方式，而不是“会不会”。',
    applyTip: (tip) => `放到关系相处上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到关系相处上，卦象的行动参考是：${action}`,
    reflection: '你希望对方感受到的，和你实际表达的，是同一件事吗？',
  },
  wealth: {
    label: '财务',
    keywords: ['钱', '财', '收入', '工资', '奖金', '投资', '理财', '生意', '买卖', '收益', '盈亏', '借钱', '欠款', '房价', '买房', '花钱', '开销', '成本'],
    lens: '取舍与投入的尺度，而不是具体收益数字。',
    applyTip: (tip) => `放到花钱、投资或合作上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到花钱、投资或合作上，卦象的行动参考是：${action}`,
    reflection: '这笔投入若没有回报，你能承受的底线在哪里？',
  },
  health: {
    label: '健康',
    keywords: ['健康', '身体', '生病', '病', '症状', '手术', '检查', '体检', '失眠', '头疼', '头痛', '胃', '心慌', '治疗', '康复', '作息'],
    lens: '作息、调养和心态的节律，不能替代医生诊断。',
    applyTip: (tip) => `放到日常照护上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到日常照护上，卦象的行动参考是：${action}`,
    reflection: '最近最该调整的一个生活习惯是什么？',
  },
  study: {
    label: '学业',
    keywords: ['考试', '考研', '考公', '学业', '学习', '成绩', '录取', '上岸', '复习', '论文', '毕业', '留学', '资格证', '刷题'],
    lens: '积累的节奏与应考时的心态，而不是分数本身。',
    applyTip: (tip) => `放到复习、考试或录取上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到复习、考试或录取上，卦象的行动参考是：${action}`,
    reflection: '把目标拆成今天能做的一小步，会是什么？',
  },
  travel: {
    label: '出行',
    keywords: ['出行', '旅行', '旅游', '出差', '搬家', '迁居', '移居', '机票', '路程', '远行', '路程', '航班'],
    lens: '路径、准备与变动之中的从容，而不是一路顺风。',
    applyTip: (tip) => `放到出行或迁居上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到出行或迁居上，卦象的行动参考是：${action}`,
    reflection: '出发之前，还有哪件事没有确认？',
  },
  family: {
    label: '家宅',
    keywords: ['家人', '家庭', '父母', '孩子', '子女', '婆媳', '居所', '装修', '老家', '亲戚', '兄弟', '姐妹'],
    lens: '相处方式与长期节奏，而不是谁对谁错。',
    applyTip: (tip) => `放到家人相处或居所安排上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到家人相处或居所安排上，卦象的行动参考是：${action}`,
    reflection: '家里最需要被听见的是谁？',
  },
  baby: {
    label: '孕育',
    keywords: ['怀孕', '孕妇', '备孕', '胎儿', '胎梦', '生产', '顺产', '剖腹产', '月子', '育儿', '宝宝', '生娃', '孩子性别', '男孩', '女孩', '男女'],
    lens: '过程是否平顺、照护是否到位，而不是性别或结果。',
    applyTip: (tip) => `放到备孕、怀孕或养育上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到备孕、怀孕或养育上，卦象的行动参考是：${action}`,
    reflection: '除了性别，你和家人能不能先把真正的期待说清楚？',
  },
  legal: {
    label: '是非',
    keywords: ['官司', '诉讼', '仲裁', '纠纷', '合同', '维权', '律师', '庭审', '判决', '争议', '赔偿'],
    lens: '证据、边界与可承受的代价，而不是输赢本身。',
    applyTip: (tip) => `放到协商或维权上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到协商或维权上，卦象的行动参考是：${action}`,
    reflection: '有没有一条不必撕破脸的解决路径？',
  },
  decision: {
    label: '抉择',
    keywords: ['选择', '决定', '要不要', '该不该', '是否', '怎么办', '如何', '机会', '未来', '方向', '犹豫'],
    lens: '取舍的时机，和自己真正愿意承担的那一部分。',
    applyTip: (tip) => `放到当下的取舍上，这一爻提醒你：${tip}。`,
    applyAction: (action) => `放到当下的取舍上，卦象的行动参考是：${action}`,
    reflection: '若两年后回看，你会希望现在怎么选？',
  },
};

/** 敏感问题的判定按优先级排列：先识别出边界，再决定解读视角 */
const BOUNDARY_PATTERNS: ReadonlyArray<readonly [BoundaryKey, RegExp]> = [
  ['gender', /(性别|男女|生男|生女|是男|是女|男孩|女孩|生娃|怀的是|肚子里的)/],
  ['medical', /(诊断|确诊|什么病|得了什么|会不会得|肿瘤|癌|化验|检查报告|指标|手术能|治疗能)/],
  ['number', /(彩票|中奖|号码|涨停|股价|股票代码|密码|特码|六合彩)/],
];

const BOUNDARY_TEXT: Readonly<Record<Exclude<BoundaryKey, null>, string>> = {
  gender: '此卦不判断胎儿性别，也不替代医学检查；下面只从「孕育过程与照护」的角度给文化参考。',
  medical: '此卦不能诊断疾病，也不替代医生意见；下面只谈作息、调养与心态上的文化参考。',
  number: '卦象无法推演彩票号码、股价等具体数字；下面只谈面对不确定时的取舍方式。',
};

/** 敏感问题强制切换到安全视角，避免用卦象给出不该给的结论 */
const BOUNDARY_TOPIC: Readonly<Record<Exclude<BoundaryKey, null>, TopicKey>> = {
  gender: 'baby',
  medical: 'health',
  number: 'decision',
};

/** 按问题文字识别问事类别；一对一匹配不到时归为「抉择」 */
export function classifyQuestion(question: string): TopicKey {
  const q = question.toLowerCase();
  for (const key of Object.keys(TOPICS) as TopicKey[]) {
    if (TOPICS[key].keywords.some((word) => q.includes(word.toLowerCase()))) return key;
  }
  return 'decision';
}

/** 识别问题中的边界类型；一条问题只取优先级最高的一种 */
export function detectBoundary(question: string): BoundaryKey {
  for (const [key, pattern] of BOUNDARY_PATTERNS) {
    if (pattern.test(question)) return key;
  }
  return null;
}

export interface FocusReading {
  /** 问事类别名称，如「事业」「孕育」 */
  topic: string;
  /** 该类别看卦的着眼点 */
  lens: string;
  /** 敏感问题的边界说明，无则为空串 */
  boundary: string;
  /** 结合本次卦爻与问题生成的解读 */
  reading: string;
  /** 引导用户回到自身决策的反问 */
  reflection: string;
  /** 解读所依据的爻位或卦辞 */
  source: string;
}

/**
 * 生成「针对你的问题」解读。
 * 卦象与取辞仍完全来自 domain/interpret，问题只决定解读视角与措辞，
 * 不改变起卦概率、卦象结果，也不对现实作结果承诺。
 */
export function focusReading(
  question: string,
  benName: string,
  interpretation: Interpretation,
): FocusReading {
  const hex = HEX_DATA[benName];
  if (!hex) throw new Error(`缺少卦数据：${benName}`);

  const boundary = detectBoundary(question);
  const key = boundary ? BOUNDARY_TOPIC[boundary] : classifyQuestion(question);
  const topic = TOPICS[key];
  const citation = interpretation.citations[0];

  const main = citation
    ? `本次取用${citation.label}（${citation.line.t}）：「${citation.line.s}」。这一爻的提示是「${citation.line.tip}」。${topic.applyTip(citation.line.tip)}`
    : `本卦卦辞「${hex.text}」：${hex.p}${topic.applyAction(hex.a)}`;

  return {
    topic: topic.label,
    lens: topic.lens,
    boundary: boundary ? BOUNDARY_TEXT[boundary] : '',
    reading: `${hex.n}卦落在你问的「${topic.label}」这件事上：${hex.s}${main}`,
    reflection: topic.reflection,
    source: citation ? citation.label : '本卦卦辞',
  };
}
