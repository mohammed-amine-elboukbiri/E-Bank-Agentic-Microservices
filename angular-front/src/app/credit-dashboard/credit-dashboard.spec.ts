import { formatDuration } from './credit-dashboard';

describe('formatDuration', () => {
  it('should stay readable whatever the delay', () => {
    expect(formatDuration(null)).toBe('—');
    expect(formatDuration(40)).toBe('40 s');
    expect(formatDuration(300)).toBe('5 min');
    expect(formatDuration(3 * 3600)).toBe('3 h');
    expect(formatDuration(5400)).toBe('1 h 30 min');
    expect(formatDuration(36 * 3600)).toBe('1 j 12 h');
    expect(formatDuration(48 * 3600)).toBe('2 j');
  });
});
