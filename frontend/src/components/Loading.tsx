import { SkeletonPlaceholder, SkeletonText } from '@carbon/react';

export function CardsSkeleton({ count = 3 }: { count?: number }) {
  return (
    <div className="bw-grid" role="status" aria-label="Loading">
      {Array.from({ length: count }, (_, i) => (
        <div className="bw-card" key={i}>
          <SkeletonPlaceholder style={{ width: '7.4rem', height: '11rem' }} />
          <div style={{ flex: 1 }}>
            <SkeletonText heading />
            <SkeletonText paragraph lineCount={3} />
          </div>
        </div>
      ))}
    </div>
  );
}

export function PageSkeleton() {
  return (
    <div className="bw-page" role="status" aria-label="Loading">
      <SkeletonText heading />
      <SkeletonText paragraph lineCount={4} />
    </div>
  );
}
