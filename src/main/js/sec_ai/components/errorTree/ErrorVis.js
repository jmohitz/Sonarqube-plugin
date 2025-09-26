import React, { useEffect, useRef } from 'react';
import ReactFlow, {
    Controls,
    Background,
    useNodesState,
    useEdgesState,
    ReactFlowProvider
} from 'reactflow';
import 'reactflow/dist/style.css';

import { useDispatch, useSelector } from 'react-redux';
import {
    selectViewMode,
    selectColorTheme,
    selectHighlightMode,
    setViewMode
} from '../../store/errorTreeReducer';

import { findProjects, getActiveproject } from '../APIs/api';
import {
    buildReactFlowElements,
    collectPathToRoot,
    collectSubtree
} from './helperCalls';

import TooltipNode from './TooltipNode';
import ResizableGroupNode from './ResizableGroupNode';
import CustomAnimatedEdge from './CustomAnimatedEdge';
import HorizontalControls from './HorizontalControls';
import ErrorLegend from './ErrorLegend';

const nodeTypes = {
    tooltipNode: TooltipNode,
    group: ResizableGroupNode,
};

const edgeTypes = {
    customAnimated: CustomAnimatedEdge
};

function ErrorVis({ onJumpToIssue }) {
    const [nodes, setNodes, onNodesChange] = useNodesState([]);
    const [edges, setEdges, onEdgesChange] = useEdgesState([]);
    const graphMapRef = useRef({});
    const flatListRef = useRef([]);
    const [fileList, setFileList] = React.useState([]);

    const dispatch = useDispatch();
    const viewMode = useSelector(selectViewMode);
    const colorTheme = useSelector(selectColorTheme);
    const highlightMode = useSelector(selectHighlightMode);

    useEffect(() => {
        async function loadData() {
            const _projects = await findProjects();
            const queryParams = new URLSearchParams(window.location.search);
            const _id = queryParams.get('id');
            const _activeProject = getActiveproject(_id, _projects);
            const _projectKey = _activeProject.key;

            const res = await fetch(`/api/measures/component?component=${_projectKey}&metricKeys=secai.cognicrypt.error.tree`);
            const json = await res.json();
            const rawValue = json?.component?.measures?.[0]?.value ?? null;

            try {
                const flatList = JSON.parse(rawValue);
                flatListRef.current = flatList;

                const graphMap = {};
                const fileSet = new Set();
                flatList.forEach(n => {
                    graphMap[n.hashcode] = n.subsequentErrors || [];
                    if (n.class) {
                        fileSet.add(n.class);
                    }
                });
                graphMapRef.current = graphMap;
                setFileList(Array.from(fileSet));

                const { nodes, edges } = buildReactFlowElements(flatList, { nodes: [], edges: [], colorTheme }, onJumpToIssue);
                setNodes(nodes);
                setEdges(edges);
            } catch (e) {
                console.error("Failed to parse error tree JSON:", e);
            }
        }

        loadData();
    }, []);

    useEffect(() => {
        if (!flatListRef.current.length) return;

        const allItems = flatListRef.current;
        const isAllSelected = !viewMode || viewMode.length === 0 || viewMode.includes('all');

        setNodes([]);
        setEdges([]);

        if (isAllSelected) {
            const fullGraphMap = {};
            allItems.forEach(item => {
                fullGraphMap[item.hashcode] = item.subsequentErrors || [];
            });
            graphMapRef.current = fullGraphMap;

            const { nodes, edges } = buildReactFlowElements(allItems, {
                nodes: [],
                edges: [],
                viewMode,
                colorTheme
            }, onJumpToIssue);

            setNodes(nodes);
            setEdges(edges);
            return;
        }

        const idMap = new Map();
        const reverseGraph = {};
        const graphMap = {};

        allItems.forEach(item => {
            const id = item.hashcode;
            idMap.set(id, item);
            graphMap[id] = item.subsequentErrors || [];
            (item.subsequentErrors || []).forEach(child => {
                if (!reverseGraph[child]) reverseGraph[child] = [];
                reverseGraph[child].push(id);
            });
        });

        const classLeaves = allItems
            .filter(item => item.class && viewMode.includes(item.class))
            .map(item => item.hashcode);

        const included = new Set();

        function dfsUp(nodeId) {
            if (included.has(nodeId)) return;
            included.add(nodeId);
            (reverseGraph[nodeId] || []).forEach(parent => dfsUp(parent));
        }

        classLeaves.forEach(dfsUp);

        const filteredItems = allItems.filter(item => included.has(item.hashcode));

        const filteredGraphMap = {};
        filteredItems.forEach(item => {
            filteredGraphMap[item.hashcode] = (item.subsequentErrors || []).filter(child =>
                included.has(child)
            );
        });

        graphMapRef.current = filteredGraphMap;

        const { nodes, edges } = buildReactFlowElements(filteredItems, {
            nodes: [],
            edges: [],
            viewMode,
            colorTheme
        }, onJumpToIssue);

        setNodes(nodes);
        setEdges(edges);
    }, [viewMode, colorTheme]);

    const handleHighlight = (nodeId) => {
        const visibleItems = viewMode.includes('all')
            ? flatListRef.current
            : flatListRef.current.filter(item => graphMapRef.current[item.hashcode]);

        // Collect paths
        const ancestor = collectPathToRoot(nodeId, graphMapRef.current);
        const children = collectSubtree(nodeId, graphMapRef.current);

        const merged = {
            nodeIds: new Set(),
            edgeIds: new Set()
        };

        if (highlightMode === 'ancestor' || highlightMode === 'chain') {
            ancestor.nodeIds.forEach(id => merged.nodeIds.add(id));
            ancestor.edgeIds.forEach(id => merged.edgeIds.add(id));
        }

        if (highlightMode === 'children' || highlightMode === 'chain') {
            children.nodeIds.forEach(id => merged.nodeIds.add(id));
            children.edgeIds.forEach(id => merged.edgeIds.add(id));
        }

        const { nodes, edges } = buildReactFlowElements(visibleItems, {
            nodes: Array.from(merged.nodeIds),
            edges: Array.from(merged.edgeIds),
            viewMode,
            colorTheme
        }, onJumpToIssue);

        setNodes(nodes);
        setEdges(edges);
    };

    const clearHighlight = () => {
        const visibleItems = viewMode.includes('all')
            ? flatListRef.current
            : flatListRef.current.filter(item => graphMapRef.current[item.hashcode]);

        const { nodes, edges } = buildReactFlowElements(visibleItems, {
            nodes: [],
            edges: [],
            viewMode,
            colorTheme
        }, onJumpToIssue);

        setNodes(nodes);
        setEdges(edges);
    };

    return (
        <ReactFlowProvider>
            <div style={{ height: '100%', width: '100%' }}>
                <div style={{ height: '100%', width: '100%', position: 'relative' }}>
                    <ReactFlow
                        nodes={nodes}
                        edges={edges}
                        nodeTypes={nodeTypes}
                        edgeTypes={edgeTypes}
                        onNodesChange={onNodesChange}
                        onEdgesChange={onEdgesChange}
                        fitView
                        nodesDraggable={false}
                        nodesConnectable={false}
                        zoomOnScroll
                        panOnDrag
                        snapToGrid
                        snapGrid={[15, 15]}
                        onPaneClick={clearHighlight}
                        onNodeClick={(_, node) => {
                            setTimeout(() => {
                                handleHighlight(node.id);
                            }, 0);
                        }}
                        
                    >
                        <Background />
                        <HorizontalControls fileList={fileList} />
                        <ErrorLegend />
                    </ReactFlow>
                </div>
            </div>
        </ReactFlowProvider>
    );
}

export default ErrorVis;
