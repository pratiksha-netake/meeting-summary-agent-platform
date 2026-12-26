function Card({ children, interactive = false, className = "" }) {
    return (
        <div
            className={`card ${interactive ? "card-interactive" : ""} ${className}`.trim()}
        >
            {children}
        </div>
    );
}

export default Card;