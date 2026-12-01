export default function SearchBar({ onSearch, query = '' }) {
	return (
		<div className="workspace-search">
			<input
				type="search"
				value={query}
				onChange={(event) => onSearch(event.target.value)}
				placeholder="Search by title or content..."
				aria-label="Search journal entries"
			/>
		</div>
	);
}
