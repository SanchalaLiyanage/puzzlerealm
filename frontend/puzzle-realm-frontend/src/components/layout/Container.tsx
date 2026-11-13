import type { ElementType, PropsWithChildren } from 'react'

interface ContainerProps extends PropsWithChildren {
  as?: ElementType
  className?: string
}

/** Single source of truth for horizontal page gutters and max width. */
export function Container({ as: Tag = 'div', className = '', children }: ContainerProps) {
  return (
    <Tag className={`mx-auto w-full max-w-[1600px] px-5 sm:px-8 xl:px-[7%] ${className}`}>
      {children}
    </Tag>
  )
}
