function Button({
    children,
    type = "button",
    variant = "primary",
    size = "md",
    onClick,
    disabled = false,
    className = "",
    ...rest
}) {
    const sizeClass = size === "sm" ? "btn-sm" : "";
    return (
        <button
            type={type}
            onClick={onClick}
            disabled={disabled}
            className={`btn btn-${variant} ${sizeClass} ${className}`.trim()}
            {...rest}
        >
            {children}
        </button>
    );
}

export default Button;