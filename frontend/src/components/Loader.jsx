function Loader({ text = "Loading..." }) {
    return (
        <div className="loader-wrap" role="status" aria-live="polite">
            <span className="spinner" aria-hidden="true" />
            <span>{text}</span>
        </div>
    );
}

export default Loader;