import { useState, type InputHTMLAttributes } from 'react'

/** Password box with a show / hide eye button. */
function PasswordInput(props: InputHTMLAttributes<HTMLInputElement>) {
  const [visible, setVisible] = useState(false)
  return (
    <div className="input-with-btn">
      <input {...props} type={visible ? 'text' : 'password'} />
      <button
        type="button"
        className="icon-btn"
        aria-label={visible ? 'Hide password' : 'Show password'}
        onClick={() => setVisible((v) => !v)}
      >
        {visible ? '🙈' : '👁'}
      </button>
    </div>
  )
}

export default PasswordInput
