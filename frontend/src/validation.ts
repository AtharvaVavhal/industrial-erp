// Input text rules. backend/.../dto/Text.java applies the same ones; change them together.

/** A value made only of these shows nothing on screen. */
// Combining marks are listed on purpose: each is matched as a single code point.
// oxlint-disable-next-line no-misleading-character-class
const INVISIBLE = /^[\p{Z}\p{Cc}\p{Cf}͏ᅟᅠ឴឵᠋-᠏⠀ㅤ︀-️ﾠ\u{E0000}-\u{E0FFF}]*$/u

/** Spaces of any kind. Joiners inside words (used by Indic scripts and emoji) are left alone. */
const PADDING = /^[\p{Z}\p{Cc}​⁠﻿]+|[\p{Z}\p{Cc}​⁠﻿]+$/gu

export const EMAIL = /^(?=[^@]{1,64}@)[\p{L}\p{M}\p{N}!#$%&'*+/=?^_`{|}~-]+(\.[\p{L}\p{M}\p{N}!#$%&'*+/=?^_`{|}~-]+)*@[\p{L}\p{N}]([\p{L}\p{M}\p{N}_-]{0,61}[\p{L}\p{M}\p{N}])?(\.[\p{L}\p{N}]([\p{L}\p{M}\p{N}_-]{0,61}[\p{L}\p{M}\p{N}])?)*$/u

/** Trims input; blank or invisible-only input becomes ''. */
export const clean = (value: string) => (INVISIBLE.test(value) ? '' : value.replace(PADDING, ''))
